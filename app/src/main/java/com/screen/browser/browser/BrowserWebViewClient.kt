package com.screen.browser.browser

import android.graphics.Bitmap
import android.net.http.SslError
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.net.toUri
import com.screen.browser.AppLog
import com.screen.browser.data.SettingsRepository
import com.screen.browser.privacy.HttpsUpgrader
import com.screen.browser.privacy.TrackerBlocker
import java.io.ByteArrayInputStream

class BrowserWebViewClient(
    private val tab: BrowserTab,
    private val blocker: TrackerBlocker,
    private val httpsUpgrader: HttpsUpgrader,
    private val settings: SettingsRepository,
) : WebViewClient() {

    override fun shouldInterceptRequest(
        view: WebView,
        request: WebResourceRequest,
    ): WebResourceResponse? {
        if (request.isForMainFrame) return null

        val current = settings.current
        if (!current.trackerBlocking || !tab.protectionEnabled) return null

        val requestHost = request.url?.host ?: return null
        // shouldInterceptRequest runs on a background thread; never touch the WebView here.
        val pageHost = tab.currentUrl.toUri().host
        if (!blocker.shouldBlock(pageHost, requestHost)) return null

        tab.recordBlocked(requestHost)
        return WebResourceResponse(
            "text/plain",
            "utf-8",
            ByteArrayInputStream(ByteArray(0)),
        )
    }

    override fun shouldOverrideUrlLoading(
        view: WebView,
        request: WebResourceRequest,
    ): Boolean {
        val uri = request.url ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false

        if (scheme == "http") {
            if (settings.current.httpsOnly && tab.protectionEnabled) {
                httpsUpgrader.upgrade(uri.toString())?.let(view::loadUrl)
                return true
            }
            return false
        }

        if (scheme !in INTERNAL_SCHEMES) {
            tab.onExternalUrl?.invoke(uri.toString())
            return true
        }
        return false
    }

    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
        tab.onPageStarted(url)
    }

    override fun onPageFinished(view: WebView, url: String) {
        tab.onPageFinished(view, url)
    }

    override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
        tab.onHistoryUpdated(view, url)
    }

    override fun onReceivedError(
        view: WebView,
        request: WebResourceRequest,
        error: WebResourceError,
    ) {
        AppLog.w(
            "WebView error: tab=${tab.id} mainFrame=${request.isForMainFrame} " +
                "url=${AppLog.urlForLog(request.url?.toString().orEmpty())} " +
                "code=${error.errorCode} description=${error.description}",
        )
        if (request.isForMainFrame && request.url?.scheme == "https") {
            tab.requestInsecureFallback(request.url.toString())
        }
        tab.onStateChanged?.invoke()
    }

    override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
        AppLog.w(
            "WebView SSL error: tab=${tab.id} url=${AppLog.urlForLog(error.url.orEmpty())}",
        )
        val failedUrl = error.url.orEmpty()
        if (isMainFrameUrl(view.url, failedUrl)) {
            tab.requestInsecureFallback(failedUrl)
        }
        handler.cancel()
        tab.onStateChanged?.invoke()
    }

    private fun isMainFrameUrl(currentUrl: String?, failedUrl: String): Boolean {
        if (currentUrl.isNullOrBlank() || failedUrl.isBlank()) return false
        return currentUrl.substringBefore('#') == failedUrl.substringBefore('#')
    }

    private companion object {
        val INTERNAL_SCHEMES = setOf("http", "https", "about", "blob")
    }
}
