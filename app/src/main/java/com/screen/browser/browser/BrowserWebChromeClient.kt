package com.screen.browser.browser

import android.net.Uri
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView

class BrowserWebChromeClient(
    private val tab: BrowserTab,
) : WebChromeClient() {

    override fun onProgressChanged(view: WebView, newProgress: Int) {
        tab.progress = newProgress
        tab.canGoBack = view.canGoBack()
        tab.canGoForward = view.canGoForward()
        tab.onStateChanged?.invoke()
    }

    override fun onReceivedTitle(view: WebView, title: String?) {
        tab.title = title.orEmpty()
        tab.onStateChanged?.invoke()
    }

    override fun onShowFileChooser(
        webView: WebView,
        filePathCallback: ValueCallback<Array<Uri>>,
        fileChooserParams: FileChooserParams,
    ): Boolean = ActivityHolder.openFileChooser(fileChooserParams, filePathCallback)
}
