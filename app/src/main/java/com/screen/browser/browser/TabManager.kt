package com.screen.browser.browser

import android.content.Context
import android.content.Intent
import android.view.ViewGroup
import android.webkit.WebView
import androidx.core.content.edit
import androidx.core.net.toUri
import com.screen.browser.AppLog
import com.screen.browser.data.SettingsRepository
import com.screen.browser.privacy.HttpsUpgrader
import com.screen.browser.privacy.TrackerBlocker
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class TabManager(
    private val context: Context,
    private val blocker: TrackerBlocker,
    private val httpsUpgrader: HttpsUpgrader,
    private val settings: SettingsRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val tabsById = LinkedHashMap<String, BrowserTab>()
    private val prefs = context.getSharedPreferences("tabs", Context.MODE_PRIVATE)

    private val _tabs = MutableStateFlow<List<TabSnapshot>>(emptyList())
    val tabs: StateFlow<List<TabSnapshot>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow<String?>(null)
    val activeTabId: StateFlow<String?> = _activeTabId.asStateFlow()

    val activeTab: StateFlow<TabSnapshot?> = combine(_tabs, _activeTabId) { list, id ->
        list.firstOrNull { it.id == id }
    }.stateIn(scope, SharingStarted.Eagerly, null)

    var onPageVisited: ((String, String) -> Unit)? = null

    private var persistJob: Job? = null

    init {
        restore()
    }

    fun openTab(url: String, makeActive: Boolean = true): String {
        while (tabsById.size >= MAX_TABS) {
            val candidate = tabsById.values
                .filter { it.id != _activeTabId.value }
                .minByOrNull { it.lastVisitedAt } ?: break
            closeTab(candidate.id)
        }

        val tab = createTab(UUID.randomUUID().toString(), url, "")
        tabsById[tab.id] = tab
        if (makeActive) activateInternal(tab.id)
        AppLog.d(
            "Tab opened: id=${tab.id} active=$makeActive " +
                "url=${AppLog.urlForLog(url)} count=${tabsById.size}",
        )
        refresh()
        return tab.id
    }

    fun selectTab(id: String) {
        if (tabsById[id] == null || id == _activeTabId.value) return
        captureActiveThumbnail()
        activateInternal(id)
        AppLog.d("Tab selected: id=$id count=${tabsById.size}")
        refresh()
    }

    fun closeTab(id: String) {
        val index = tabsById.keys.indexOf(id)
        val tab = tabsById.remove(id) ?: return
        tab.destroy()

        if (_activeTabId.value == id) {
            val next = tabsById.keys.elementAtOrNull(index.coerceAtMost(tabsById.size - 1))
            _activeTabId.value = next
        }
        AppLog.d(
            "Tab closed: id=$id remaining=${tabsById.size} active=${_activeTabId.value}",
        )
        refresh()
    }

    fun closeAll() {
        AppLog.d("Tabs close all: count=${tabsById.size}")
        tabsById.values.forEach { it.destroy() }
        tabsById.clear()
        _activeTabId.value = null
        refresh()
        persist()
    }

    fun loadInActive(url: String) = active()?.load(url)

    fun webView(id: String, uiContext: Context? = null): WebView? = tabsById[id]?.let { tab ->
        uiContext?.let(tab::attachContext)
        val view = tab.view
        if (view == null) AppLog.w("WebView lookup failed: tab=$id")
        view?.also { web -> (web.parent as? ViewGroup)?.removeView(web) }
    }

    fun goBack() = active()?.goBack()

    fun goForward() = active()?.goForward()

    fun reload() = active()?.reload()

    fun stopLoading() = active()?.stopLoading()

    fun setProtection(enabled: Boolean) {
        val tab = active() ?: return
        tab.protectionEnabled = enabled
        tab.reload()
        refresh()
    }

    fun applyDesktopMode(enabled: Boolean) {
        tabsById.values.forEach { it.applyDesktopMode(enabled) }
        refresh()
    }

    fun findInPage(query: String) = active()?.find(query)

    fun findNext(forward: Boolean) = active()?.findNext(forward)

    fun clearFind() = active()?.clearFind()

    fun loadInsecureFallback(tabId: String) = tabsById[tabId]?.loadInsecureFallback()

    fun dismissInsecureFallback(tabId: String) = tabsById[tabId]?.dismissInsecureFallback()

    fun resetHttpsFallbacks() = httpsUpgrader.reset()

    fun clearCaches() {
        tabsById.values.forEach { it.peekView()?.clearCache(true) }
    }

    fun destroy() {
        closeAll()
        scope.cancel()
    }

    private fun createTab(id: String, url: String, title: String): BrowserTab =
        BrowserTab(
            id = id,
            initialUrl = url,
            initialTitle = title,
            context = context,
            blocker = blocker,
            httpsUpgrader = httpsUpgrader,
            settingsRepository = settings,
        ).apply {
            onStateChanged = { refresh() }
            onExternalUrl = { openExternal(it) }
            onPageVisited = { visitedUrl, visitedTitle ->
                this@TabManager.onPageVisited?.invoke(visitedUrl, visitedTitle)
            }
        }

    private fun activateInternal(id: String) {
        _activeTabId.value = id
        tabsById[id]?.lastVisitedAt = System.currentTimeMillis()
    }

    fun captureActiveThumbnail() {
        _activeTabId.value?.let { tabsById[it]?.captureThumbnail() }
        refresh()
    }

    private fun active(): BrowserTab? = _activeTabId.value?.let { tabsById[it] }

    private fun refresh() {
        _tabs.value = tabsById.values.map { tab ->
            TabSnapshot(
                id = tab.id,
                url = tab.currentUrl,
                title = tab.title,
                progress = tab.progress,
                canGoBack = tab.canGoBack,
                canGoForward = tab.canGoForward,
                isHttps = tab.isHttps,
                blockedDomains = tab.blockedDomains.toList(),
                protectionEnabled = tab.protectionEnabled,
                insecureFallbackUrl = tab.insecureFallbackUrl,
                thumbnail = tab.thumbnail,
            )
        }
        schedulePersist()
    }

    private fun schedulePersist() {
        persistJob?.cancel()
        persistJob = scope.launch {
            delay(350)
            persist()
        }
    }

    private fun persist() {
        if (tabsById.isEmpty()) {
            prefs.edit {
                remove(KEY_TABS)
                remove(KEY_ACTIVE)
            }
            return
        }

        val array = JSONArray()
        tabsById.values.forEach { tab ->
            array.put(
                JSONObject()
                    .put("id", tab.id)
                    .put("url", tab.currentUrl)
                    .put("title", tab.title),
            )
        }
        prefs.edit {
            putString(KEY_TABS, array.toString())
            putString(KEY_ACTIVE, _activeTabId.value)
        }
    }

    private fun restore() {
        val raw = prefs.getString(KEY_TABS, null) ?: return
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return

        for (index in 0 until array.length()) {
            val obj = array.optJSONObject(index) ?: continue
            val url = obj.optString("url")
            if (url.isBlank()) continue
            if (!UrlUtils.isWebUrl(url) && !url.equals("about:blank", ignoreCase = true)) continue
            val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
            tabsById[id] = createTab(id, url, obj.optString("title"))
        }

        val savedActive = prefs.getString(KEY_ACTIVE, null)
        _activeTabId.value = savedActive?.takeIf { tabsById.containsKey(it) }
            ?: tabsById.keys.firstOrNull()
        AppLog.d("Tabs restored: count=${tabsById.size} active=${_activeTabId.value}")

        if (tabsById.isNotEmpty()) refresh()
    }

    private fun openExternal(url: String) {
        val uri = runCatching { url.toUri() }.getOrNull() ?: return
        val scheme = uri.scheme?.lowercase() ?: return
        if (scheme in BLOCKED_EXTERNAL_SCHEMES) return

        val intent = Intent(Intent.ACTION_VIEW, uri)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    private companion object {
        const val MAX_TABS = 12
        const val KEY_TABS = "tabs_json"
        const val KEY_ACTIVE = "active_tab"
        val BLOCKED_EXTERNAL_SCHEMES = setOf(
            "intent", "file", "content", "javascript", "data", "about", "blob",
        )
    }
}
