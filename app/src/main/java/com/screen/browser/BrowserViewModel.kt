package com.screen.browser

import android.app.Application
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.webkit.WebView
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.screen.browser.browser.TabManager
import com.screen.browser.browser.TabSnapshot
import com.screen.browser.browser.UrlUtils
import com.screen.browser.crash.CrashReport
import com.screen.browser.crash.CrashReporter
import com.screen.browser.data.AppSettings
import com.screen.browser.data.AppTheme
import com.screen.browser.data.LibraryRepository
import com.screen.browser.data.SearchEngine
import com.screen.browser.data.SettingsRepository
import com.screen.browser.data.db.AppDatabase
import com.screen.browser.data.db.Bookmark
import com.screen.browser.data.db.HistoryEntry
import com.screen.browser.privacy.FireController
import com.screen.browser.privacy.HttpsUpgrader
import com.screen.browser.privacy.TrackerBlocker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Home : Screen
    data object Browser : Screen
    data object Tabs : Screen
    data object Settings : Screen
    data object Bookmarks : Screen
    data object History : Screen
    data object DebugLog : Screen
    data object CrashReports : Screen
}

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val database = AppDatabase.get(application)
    private val library = LibraryRepository(database)
    private val trackerBlocker = TrackerBlocker(application)
    private val httpsUpgrader = HttpsUpgrader()
    private val tabManager = TabManager(
        context = application,
        blocker = trackerBlocker,
        httpsUpgrader = httpsUpgrader,
        settings = settingsRepository,
    )
    private val fireController = FireController(application, tabManager, database)

    val settings: StateFlow<AppSettings> = settingsRepository.settings
    val debugLogs: StateFlow<List<DebugLogEntry>> = AppLog.entries
    val hasCapturedLog: StateFlow<Boolean> = AppLog.hasCapturedLog
    val crashReports: StateFlow<List<CrashReport>> = CrashReporter.reports
    val tabs: StateFlow<List<TabSnapshot>> = tabManager.tabs
    val activeTab: StateFlow<TabSnapshot?> = tabManager.activeTab

    val bookmarks: StateFlow<List<Bookmark>> = library.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val history: StateFlow<List<HistoryEntry>> = library.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _screen = MutableStateFlow<Screen>(Screen.Home)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _burning = MutableStateFlow(false)
    val burning: StateFlow<Boolean> = _burning.asStateFlow()

    private val _findVisible = MutableStateFlow(false)
    val findVisible: StateFlow<Boolean> = _findVisible.asStateFlow()

    init {
        tabManager.onPageVisited = { url, title ->
            viewModelScope.launch {
                library.recordVisit(title.ifBlank { UrlUtils.displayUrl(url) }, url)
            }
        }
        viewModelScope.launch {
            settings.collect { current ->
                if (BuildConfig.DEBUG) {
                    WebView.setWebContentsDebuggingEnabled(current.webViewDebugging)
                    AppLog.setCaptureEnabled(current.logCapture)
                }
            }
        }
    }

    fun navigate(target: Screen) {
        AppLog.d("Navigate: $target")
        if (target == Screen.Tabs) tabManager.captureActiveThumbnail()
        _screen.value = target
    }

    fun webViewFor(tabId: String, context: Context? = null): WebView? =
        tabManager.webView(tabId, context)

    fun openSearch(query: String) {
        AppLog.d("Search: engine=${settingsRepository.current.searchEngine.key}")
        val url = UrlUtils.toUrlOrSearch(query, settingsRepository.current.searchEngine)
        openNewTab(url)
    }

    fun openNewTab(url: String = settingsRepository.current.searchEngine.homeUrl) {
        AppLog.d("Open new tab: url=${AppLog.urlForLog(url)}")
        tabManager.openTab(url)
        _screen.value = Screen.Browser
    }

    fun openUrl(url: String) {
        AppLog.d("Open URL: url=${AppLog.urlForLog(url)}")
        tabManager.openTab(url)
        _screen.value = Screen.Browser
    }

    fun submitOmnibox(input: String) {
        val value = input.trim()
        if (value.isEmpty()) return

        if (tabManager.activeTab.value == null) {
            openSearch(value)
            return
        }

        val url = UrlUtils.toUrlOrSearch(value, settingsRepository.current.searchEngine)
        tabManager.loadInActive(url)
        _screen.value = Screen.Browser
    }

    fun selectTab(id: String) {
        tabManager.selectTab(id)
        _screen.value = Screen.Browser
    }

    fun closeTab(id: String) {
        AppLog.d("Close tab requested: id=$id")
        tabManager.closeTab(id)
        if (tabManager.tabs.value.isEmpty()) _screen.value = Screen.Home
    }

    fun closeAllTabs() {
        AppLog.d("Close all tabs requested")
        tabManager.closeAll()
        _screen.value = Screen.Home
    }

    fun goBack() = tabManager.goBack()

    fun goForward() = tabManager.goForward()

    fun reload() = tabManager.reload()

    fun stopLoading() = tabManager.stopLoading()

    fun toggleSiteProtection(enabled: Boolean) = tabManager.setProtection(enabled)

    fun loadInsecureFallback(tabId: String) = tabManager.loadInsecureFallback(tabId)

    fun dismissInsecureFallback(tabId: String) = tabManager.dismissInsecureFallback(tabId)

    fun setDesktopMode(enabled: Boolean) {
        AppLog.d("Setting desktop mode: $enabled")
        settingsRepository.setDesktopMode(enabled)
        tabManager.applyDesktopMode(enabled)
    }

    fun setWebViewDebugging(enabled: Boolean) {
        AppLog.d("Setting WebView debugging: $enabled")
        if (BuildConfig.DEBUG) WebView.setWebContentsDebuggingEnabled(enabled)
        settingsRepository.setWebViewDebugging(enabled)
    }

    fun setLogCapture(enabled: Boolean) {
        AppLog.d("Setting log capture: $enabled")
        settingsRepository.setLogCapture(enabled)
        AppLog.setCaptureEnabled(enabled)
    }

    fun shareCapturedLog() {
        val file = AppLog.capturedLogFile() ?: return
        if (!file.exists()) return
        val app = getApplication<Application>()
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(app.contentResolver, "5cr33n debug log", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            app.startActivity(
                Intent.createChooser(send, "Share debug log")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }.onFailure { AppLog.w("Share debug log failed", it) }
    }

    fun clearCapturedLog() {
        AppLog.d("Clear captured log requested")
        AppLog.clearCapturedLog()
    }

    fun findInPage(query: String) {
        _findVisible.value = true
        tabManager.findInPage(query)
    }

    fun findNext(forward: Boolean) = tabManager.findNext(forward)

    fun closeFind() {
        _findVisible.value = false
        tabManager.clearFind()
    }

    fun addBookmark() {
        val tab = tabManager.activeTab.value ?: return
        viewModelScope.launch {
            library.addBookmark(tab.displayTitle, tab.url)
        }
    }

    fun openBookmark(bookmark: Bookmark) {
        openUrl(bookmark.url)
    }

    fun removeBookmark(bookmark: Bookmark) {
        viewModelScope.launch { library.removeBookmark(bookmark) }
    }

    fun clearBookmarks() {
        viewModelScope.launch { library.clearBookmarks() }
    }

    fun removeHistory(entry: HistoryEntry) {
        viewModelScope.launch { library.removeHistory(entry) }
    }

    fun clearHistory() {
        viewModelScope.launch { library.clearHistory() }
    }

    fun fire() {
        if (_burning.value) return
        AppLog.d("Fire requested")
        _burning.value = true
        _findVisible.value = false
        _screen.value = Screen.Home
        viewModelScope.launch {
            // Let Compose detach the WebViews before they are destroyed.
            delay(300)
            runCatching { fireController.burn() }
        }
    }

    fun finishFireAnimation() {
        _burning.value = false
    }

    fun setTrackerBlocking(enabled: Boolean) {
        AppLog.d("Setting tracker blocking: $enabled")
        settingsRepository.setTrackerBlocking(enabled)
    }

    fun setHttpsOnly(enabled: Boolean) {
        AppLog.d("Setting HTTPS only: $enabled")
        settingsRepository.setHttpsOnly(enabled)
    }

    fun setSearchEngine(engine: SearchEngine) {
        AppLog.d("Setting search engine: ${engine.key}")
        settingsRepository.setSearchEngine(engine)
    }

    fun setClearOnExit(enabled: Boolean) {
        AppLog.d("Setting clear on exit: $enabled")
        settingsRepository.setClearOnExit(enabled)
    }

    fun setTheme(theme: AppTheme) {
        AppLog.d("Setting theme: ${theme.name}")
        settingsRepository.setTheme(theme)
    }

    fun clearDebugLog() = AppLog.clear()

    fun shareCrashReport(report: CrashReport) {
        if (!report.file.exists()) {
            CrashReporter.refresh()
            return
        }
        val app = getApplication<Application>()
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", report.file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(app.contentResolver, "5cr33n crash report", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            app.startActivity(
                Intent.createChooser(send, "Share crash report")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }.onFailure { AppLog.w("Share crash report failed", it) }
    }

    fun clearCrashReports() = CrashReporter.clear()

    fun clearOnExitIfNeeded() {
        if (!settingsRepository.current.clearOnExit) return
        AppLog.d("Clear on exit requested")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch { runCatching { fireController.burn() } }
    }

    override fun onCleared() {
        tabManager.destroy()
    }

    fun onBack(): Boolean {
        when (_screen.value) {
            Screen.Home -> return false
            Screen.Browser -> {
                val tab = tabManager.activeTab.value
                if (tab?.canGoBack == true) {
                    tabManager.goBack()
                } else {
                    _screen.value = Screen.Home
                }
                return true
            }
            Screen.DebugLog, Screen.CrashReports -> {
                _screen.value = Screen.Settings
                return true
            }
            else -> {
                _screen.value = if (tabManager.tabs.value.isEmpty()) Screen.Home else Screen.Browser
                return true
            }
        }
    }
}
