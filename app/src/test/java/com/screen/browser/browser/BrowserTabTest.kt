package com.screen.browser.browser

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.screen.browser.data.SettingsRepository
import com.screen.browser.privacy.HttpsUpgrader
import com.screen.browser.privacy.TrackerBlocker
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BrowserTabTest {

    private lateinit var tab: BrowserTab

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        tab = BrowserTab(
            id = "tab",
            initialUrl = "https://example.com/",
            initialTitle = "",
            context = context,
            blocker = TrackerBlocker(emptySet()),
            httpsUpgrader = HttpsUpgrader(),
            settingsRepository = SettingsRepository(context),
        )
    }

    @After
    fun tearDown() {
        tab.destroy()
    }

    @Test
    fun `https failure exposes an explicit http fallback`() {
        tab.requestInsecureFallback("https://example.com/path?q=1")

        assertEquals("http://example.com/path?q=1", tab.insecureFallbackUrl)
    }

    @Test
    fun `confirming the fallback loads the http url`() {
        tab.requestInsecureFallback("https://example.com/path")

        tab.loadInsecureFallback()

        assertEquals("http://example.com/path", tab.currentUrl)
        assertNull(tab.insecureFallbackUrl)
    }

    @Test
    fun `dismissing the fallback keeps http urls upgraded`() {
        tab.requestInsecureFallback("https://example.com/path")
        tab.dismissInsecureFallback()

        tab.load("http://example.com/other")

        assertNull(tab.insecureFallbackUrl)
        assertEquals("https://example.com/other", tab.currentUrl)
    }

    @Test
    fun `http failures do not create a fallback prompt`() {
        tab.requestInsecureFallback("http://example.com/path")

        assertNull(tab.insecureFallbackUrl)
    }
}
