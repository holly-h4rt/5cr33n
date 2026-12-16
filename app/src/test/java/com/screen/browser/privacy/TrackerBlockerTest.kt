package com.screen.browser.privacy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackerBlockerTest {

    private val blocker = TrackerBlocker(
        setOf(
            "doubleclick.net",
            "google-analytics.com",
            "example.co.uk",
            "tracker.io",
        ),
    )

    @Test
    fun `blocks third-party tracker subdomain`() {
        assertTrue(blocker.shouldBlock("news.example.com", "stats.doubleclick.net"))
    }

    @Test
    fun `allows requests that stay on the page registrable domain`() {
        assertFalse(blocker.shouldBlock("shop.example.co.uk", "ads.example.co.uk"))
    }

    @Test
    fun `allows unknown hosts`() {
        assertFalse(blocker.shouldBlock("example.com", "cdn.example.com"))
        assertFalse(blocker.shouldBlock("example.com", "fonts.googleapis.com"))
    }

    @Test
    fun `allows everything when the page host is unknown`() {
        assertFalse(blocker.shouldBlock(null, "doubleclick.net"))
        assertFalse(blocker.shouldBlock("", "doubleclick.net"))
    }

    @Test
    fun `matches exact listed domain`() {
        assertTrue(blocker.shouldBlock("example.com", "tracker.io"))
    }

    @Test
    fun `does not match partial labels`() {
        assertFalse(blocker.shouldBlock("example.com", "notdoubleclick.net"))
        assertFalse(blocker.shouldBlock("example.com", "doubleclick.net.evil.test"))
    }

    @Test
    fun `computes registrable domain for multi-part suffixes`() {
        assertEquals("example.co.uk", TrackerBlocker.registrableDomain("a.b.example.co.uk"))
        assertEquals("example.com", TrackerBlocker.registrableDomain("www.example.com"))
    }

    @Test
    fun `keeps ip addresses intact`() {
        assertEquals("192.168.0.1", TrackerBlocker.registrableDomain("192.168.0.1"))
    }

    @Test
    fun `normalizes host with port and trailing dot`() {
        assertEquals("example.com", TrackerBlocker.normalize("Example.COM.:443"))
    }
}
