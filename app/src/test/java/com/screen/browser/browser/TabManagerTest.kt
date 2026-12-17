package com.screen.browser.browser

import android.app.Activity
import android.content.Context
import android.content.MutableContextWrapper
import android.view.ContextThemeWrapper
import androidx.test.core.app.ApplicationProvider
import com.screen.browser.data.SettingsRepository
import com.screen.browser.privacy.HttpsUpgrader
import com.screen.browser.privacy.TrackerBlocker
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TabManagerTest {

    private lateinit var context: Context
    private lateinit var manager: TabManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        manager = TabManager(
            context = context,
            blocker = TrackerBlocker(emptySet()),
            httpsUpgrader = HttpsUpgrader(),
            settings = SettingsRepository(context),
        )
    }

    @After
    fun tearDown() {
        manager.destroy()
    }

    @Test
    fun `closing the active tab selects the next neighbor`() {
        val first = manager.openTab("https://example.com/1")
        val second = manager.openTab("https://example.com/2")
        val third = manager.openTab("https://example.com/3")

        manager.selectTab(second)
        manager.closeTab(second)

        assertEquals(third, manager.activeTabId.value)
        assertEquals(listOf(first, third), manager.tabs.value.map { it.id })
    }

    @Test
    fun `closing the active last tab selects the previous neighbor`() {
        val first = manager.openTab("https://example.com/1")
        val second = manager.openTab("https://example.com/2")
        val third = manager.openTab("https://example.com/3")

        manager.selectTab(third)
        manager.closeTab(third)

        assertEquals(second, manager.activeTabId.value)
        assertEquals(listOf(first, second), manager.tabs.value.map { it.id })
    }

    @Test
    fun `closing the last tab leaves no active tab`() {
        val only = manager.openTab("https://example.com")

        manager.closeTab(only)

        assertNull(manager.activeTabId.value)
        assertTrue(manager.tabs.value.isEmpty())
    }

    @Test
    fun `webViewFor a closed tab returns null`() {
        val tabId = manager.openTab("https://example.com")

        manager.closeTab(tabId)

        assertNull(manager.webView(tabId, context))
    }

    @Test
    @Config(sdk = [33])
    fun `webViewFor an open tab uses the activity-themed context`() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val tabId = manager.openTab("https://example.com")

        val view = manager.webView(tabId, activity)

        assertNotNull(view)
        val wrapper = view!!.context as MutableContextWrapper
        assertTrue(wrapper.baseContext is ContextThemeWrapper)

        manager.closeTab(tabId)
        assertNull(manager.webView(tabId, activity))
    }

    @Test
    @Config(sdk = [33])
    fun `page visits are forwarded without recursive callback`() {
        val visits = mutableListOf<Pair<String, String>>()
        manager.onPageVisited = { url, title -> visits += url to title }
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val tabId = manager.openTab("https://example.com/")
        val view = manager.webView(tabId, activity)

        assertNotNull(view)
        view!!.webViewClient.onPageFinished(view, "https://example.com/page")

        assertEquals(1, visits.count { it.first == "https://example.com/page" })
    }
}
