package com.screen.browser.privacy

import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebView
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

@Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
class CookieClearingTest {

    @Test
    fun `waits for asynchronous cookie removal before flushing`() = runBlocking {
        val manager = FakeCookieManager(callbackDelayMs = 100)

        clearAllCookies(manager, timeoutMs = 2_000)

        assertTrue(manager.removeCalled)
        assertTrue(manager.callbackCompleted)
        assertTrue(manager.flushSawCompletedCallback)
    }

    private class FakeCookieManager(
        private val callbackDelayMs: Long,
    ) : CookieManager() {
        @Volatile
        var removeCalled = false

        @Volatile
        var callbackCompleted = false

        @Volatile
        var flushSawCompletedCallback = false

        override fun setAcceptCookie(accept: Boolean) = Unit

        override fun acceptCookie(): Boolean = true

        override fun setAcceptThirdPartyCookies(webView: WebView?, accept: Boolean) = Unit

        override fun acceptThirdPartyCookies(webView: WebView?): Boolean = false

        override fun setCookie(url: String?, value: String?) = Unit

        override fun setCookie(
            url: String?,
            value: String?,
            callback: ValueCallback<Boolean>?,
        ) {
            callback?.onReceiveValue(true)
        }

        override fun getCookie(url: String?): String? = null

        override fun removeSessionCookie() = Unit

        override fun removeSessionCookies(callback: ValueCallback<Boolean>?) {
            callback?.onReceiveValue(true)
        }

        override fun removeAllCookie() = Unit

        override fun removeAllCookies(callback: ValueCallback<Boolean>?) {
            removeCalled = true
            Thread {
                Thread.sleep(callbackDelayMs)
                callbackCompleted = true
                callback?.onReceiveValue(true)
            }.start()
        }

        override fun hasCookies(): Boolean = false

        override fun removeExpiredCookie() = Unit

        override fun flush() {
            flushSawCompletedCallback = callbackCompleted
        }
    }
}
