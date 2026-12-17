package com.screen.browser.browser

import android.content.Context
import android.net.Uri
import android.os.Looper
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import androidx.test.core.app.ApplicationProvider
import com.screen.browser.data.SettingsRepository
import com.screen.browser.privacy.HttpsUpgrader
import com.screen.browser.privacy.TrackerBlocker
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BrowserWebViewClientTest {

    private lateinit var context: Context
    private lateinit var tab: BrowserTab
    private lateinit var client: BrowserWebViewClient

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        tab = BrowserTab(
            id = "tab",
            initialUrl = "https://example.com/",
            initialTitle = "",
            context = context,
            blocker = TrackerBlocker(emptySet()),
            httpsUpgrader = HttpsUpgrader(),
            settingsRepository = SettingsRepository(context),
        )
        client = BrowserWebViewClient(
            tab = tab,
            blocker = TrackerBlocker(setOf("tracker.example")),
            httpsUpgrader = HttpsUpgrader(),
            settings = SettingsRepository(context),
        )
    }

    @After
    fun tearDown() {
        tab.destroy()
    }

    @Test
    fun `tracker requests do not read the WebView from the background thread`() {
        val view = ThrowingWebView(context).apply { failOnGetUrl = true }
        val request = FakeRequest(Uri.parse("https://tracker.example/pixel.png"))
        val executor = Executors.newSingleThreadExecutor()

        val response = try {
            executor.submit<WebResourceResponse?> {
                client.shouldInterceptRequest(view, request)
            }.get(5, TimeUnit.SECONDS)
        } finally {
            executor.shutdownNow()
        }

        assertNotNull(response)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(listOf("tracker.example"), tab.blockedDomains.toList())
    }

    private class ThrowingWebView(context: Context) : WebView(context) {
        var failOnGetUrl = false

        override fun getUrl(): String? {
            if (failOnGetUrl) error("WebView.getUrl must not be called from a background thread")
            return super.getUrl()
        }
    }

    private class FakeRequest(
        private val requestUrl: Uri,
        private val mainFrame: Boolean = false,
    ) : WebResourceRequest {
        override fun getUrl(): Uri = requestUrl
        override fun isForMainFrame(): Boolean = mainFrame
        override fun isRedirect(): Boolean = false
        override fun hasGesture(): Boolean = false
        override fun getMethod(): String = "GET"
        override fun getRequestHeaders(): Map<String, String> = emptyMap()
    }
}
