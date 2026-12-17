package com.screen.browser.browser

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.MutableContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import android.view.ContextThemeWrapper
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import androidx.core.net.toUri
import com.screen.browser.AppLog
import com.screen.browser.R
import com.screen.browser.data.SettingsRepository
import com.screen.browser.privacy.HttpsUpgrader
import com.screen.browser.privacy.TrackerBlocker
import kotlin.math.max

@SuppressLint("SetJavaScriptEnabled")
class BrowserTab(
    val id: String,
    initialUrl: String,
    initialTitle: String,
    private val context: Context,
    private val blocker: TrackerBlocker,
    private val httpsUpgrader: HttpsUpgrader,
    private val settingsRepository: SettingsRepository,
) {
    @Volatile
    var currentUrl: String = initialUrl
        private set
    var title: String = initialTitle
    var progress: Int = 0
        internal set
    var canGoBack: Boolean = false
        internal set
    var canGoForward: Boolean = false
        internal set
    var isHttps: Boolean = initialUrl.startsWith("https://", ignoreCase = true)
        internal set
    var protectionEnabled: Boolean = true
    var desktopMode: Boolean = settingsRepository.current.desktopMode
    var insecureFallbackUrl: String? = null
        private set
    var thumbnail: Bitmap? = null
        private set
    var lastVisitedAt: Long = System.currentTimeMillis()

    internal val blockedDomains = LinkedHashSet<String>()
    internal var onStateChanged: (() -> Unit)? = null
    internal var onExternalUrl: ((String) -> Unit)? = null
    internal var onPageVisited: ((String, String) -> Unit)? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private val contextWrapper = MutableContextWrapper(
        ContextThemeWrapper(context, R.style.Theme_ScreenBrowser),
    )
    private val defaultUserAgent: String by lazy {
        runCatching { WebSettings.getDefaultUserAgent(contextWrapper) }.getOrDefault("")
    }
    private var webView: WebView? = null
    private var loaded = false
    private var destroyed = false

    val view: WebView?
        get() {
            if (destroyed) {
                AppLog.d("WebView skipped: tab=$id is destroyed")
                return null
            }
            if (webView == null) {
                AppLog.d("WebView create: tab=$id")
                webView = createWebView()
                if (webView != null && !loaded) {
                    loaded = true
                    val initialUrl = resolveUrl(currentUrl) ?: ABOUT_BLANK
                    AppLog.d("WebView load: tab=$id url=${AppLog.urlForLog(initialUrl)}")
                    webView?.loadUrl(initialUrl)
                } else if (webView == null) {
                    AppLog.w("WebView unavailable: tab=$id")
                }
            }
            return webView
        }

    fun peekView(): WebView? = webView

    internal fun attachContext(uiContext: Context) {
        val base = uiContext.findActivity() ?: context.applicationContext
        AppLog.d("WebView attach: tab=$id activity=${base is Activity}")
        contextWrapper.baseContext = ContextThemeWrapper(base, R.style.Theme_ScreenBrowser)
    }

    fun load(url: String) {
        if (destroyed) return
        val target = resolveUrl(url) ?: return
        AppLog.d("Tab load: tab=$id url=${AppLog.urlForLog(target)}")
        insecureFallbackUrl = null
        currentUrl = target
        isHttps = target.startsWith("https://", ignoreCase = true)
        progress = 0
        peekView()?.loadUrl(target)
        notifyStateChanged()
    }

    internal fun requestInsecureFallback(httpsUrl: String) {
        if (destroyed) return
        val uri = runCatching { httpsUrl.toUri() }.getOrNull() ?: return
        if (!uri.scheme.equals("https", ignoreCase = true)) return
        val fallback = uri.buildUpon().scheme("http").build().toString()
        if (insecureFallbackUrl != fallback) {
            insecureFallbackUrl = fallback
            notifyStateChanged()
        }
    }

    fun loadInsecureFallback() {
        val url = insecureFallbackUrl ?: return
        httpsUpgrader.allowFallback(url)
        load(url)
    }

    fun dismissInsecureFallback() {
        if (insecureFallbackUrl == null) return
        insecureFallbackUrl = null
        notifyStateChanged()
    }

    fun reload() {
        load(currentUrl)
    }

    fun stopLoading() {
        peekView()?.stopLoading()
    }

    fun goBack() {
        val web = peekView() ?: return
        if (web.canGoBack()) {
            AppLog.d("Tab back: tab=$id")
            web.goBack()
        }
    }

    fun goForward() {
        val web = peekView() ?: return
        if (web.canGoForward()) {
            AppLog.d("Tab forward: tab=$id")
            web.goForward()
        }
    }

    fun applyDesktopMode(enabled: Boolean) {
        desktopMode = enabled
        val web = peekView() ?: return
        if (enabled) {
            web.settings.userAgentString = DESKTOP_UA
        } else if (defaultUserAgent.isNotBlank()) {
            web.settings.userAgentString = defaultUserAgent
        }
        load(currentUrl)
    }

    fun find(query: String) {
        if (query.isBlank()) return
        peekView()?.findAllAsync(query)
    }

    fun findNext(forward: Boolean) {
        peekView()?.findNext(forward)
    }

    fun clearFind() {
        peekView()?.clearMatches()
    }

    fun captureThumbnail() {
        val web = peekView() ?: return
        if (web.width <= 0 || web.height <= 0) return
        runCatching {
            val full = createBitmap(web.width, web.height, Bitmap.Config.ARGB_8888)
            web.draw(Canvas(full))
            val scaled = full.scale(max(1, web.width / 4), max(1, web.height / 4))
            if (scaled !== full) full.recycle()
            thumbnail = scaled
        }
    }

    fun destroy() {
        AppLog.d("Tab destroy: tab=$id")
        destroyed = true
        thumbnail = null
        val web = webView ?: return
        (web.parent as? ViewGroup)?.removeView(web)
        web.stopLoading()
        web.clearHistory()
        web.removeAllViews()
        web.destroy()
        webView = null
    }

    internal fun recordBlocked(host: String) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { recordBlocked(host) }
            return
        }
        if (destroyed) return
        if (blockedDomains.size >= 100) return
        if (blockedDomains.add(TrackerBlocker.normalize(host))) notifyStateChanged()
    }

    private fun notifyStateChanged() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            onStateChanged?.invoke()
        } else {
            mainHandler.post { onStateChanged?.invoke() }
        }
    }

    internal fun onPageStarted(url: String) {
        AppLog.d("Page started: tab=$id url=${AppLog.urlForLog(url)}")
        insecureFallbackUrl = null
        currentUrl = url
        isHttps = url.startsWith("https://", ignoreCase = true)
        progress = 0
        canGoBack = webView?.canGoBack() ?: false
        canGoForward = webView?.canGoForward() ?: false
        notifyStateChanged()
    }

    internal fun onPageFinished(web: WebView, url: String) {
        AppLog.d("Page finished: tab=$id url=${AppLog.urlForLog(url)}")
        currentUrl = url
        isHttps = url.startsWith("https://", ignoreCase = true)
        title = web.title.orEmpty()
        canGoBack = web.canGoBack()
        canGoForward = web.canGoForward()
        progress = 100
        lastVisitedAt = System.currentTimeMillis()
        notifyStateChanged()
        if (url.startsWith("http")) onPageVisited?.invoke(url, title)
    }

    internal fun onHistoryUpdated(web: WebView, url: String) {
        currentUrl = url
        canGoBack = web.canGoBack()
        canGoForward = web.canGoForward()
        notifyStateChanged()
    }

    private fun resolveUrl(url: String): String? {
        val scheme = runCatching { url.toUri().scheme?.lowercase() }.getOrNull() ?: return null
        if (scheme !in ALLOWED_SCHEMES) return null
        if (scheme == "about" && !url.equals(ABOUT_BLANK, ignoreCase = true)) return null
        if (scheme == "http" && settingsRepository.current.httpsOnly && protectionEnabled) {
            return httpsUpgrader.upgrade(url)
        }
        return url
    }

    private fun createWebView(): WebView? = runCatching {
        WebView(contextWrapper).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                loadsImagesAutomatically = true
                mediaPlaybackRequiresUserGesture = true
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                setSupportMultipleWindows(false)
                javaScriptCanOpenWindowsAutomatically = false
                setSafeBrowsingEnabled(true)
                cacheMode = WebSettings.LOAD_DEFAULT
                if (desktopMode) {
                    userAgentString = DESKTOP_UA
                } else if (defaultUserAgent.isNotBlank()) {
                    userAgentString = defaultUserAgent
                }
            }
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
            webViewClient = BrowserWebViewClient(
                tab = this@BrowserTab,
                blocker = blocker,
                httpsUpgrader = httpsUpgrader,
                settings = settingsRepository,
            )
            webChromeClient = BrowserWebChromeClient(tab = this@BrowserTab)
        }
    }.onFailure {
        AppLog.e("WebView creation failed: tab=$id", it)
    }.getOrNull()

    private fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    private companion object {
        const val ABOUT_BLANK = "about:blank"
        val ALLOWED_SCHEMES = setOf("http", "https", "about")
        const val DESKTOP_UA =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
    }
}
