package com.screen.browser.privacy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HttpsUpgraderTest {

    private val upgrader = HttpsUpgrader()

    @Test
    fun `upgrades plain http keeping path and query`() {
        assertEquals(
            "https://example.com/a/b?x=1&y=2",
            upgrader.upgrade("http://example.com/a/b?x=1&y=2"),
        )
    }

    @Test
    fun `ignores urls that are already secure`() {
        assertNull(upgrader.upgrade("https://example.com"))
        assertNull(upgrader.upgrade("about:blank"))
    }

    @Test
    fun `allows http only after an explicit fallback decision`() {
        upgrader.allowFallback("https://legacy.example.org/login")
        assertTrue(upgrader.hasFailed("legacy.example.org"))
        assertEquals(
            "http://legacy.example.org/page",
            upgrader.upgrade("http://legacy.example.org/page"),
        )
    }

    @Test
    fun `other hosts are still upgraded`() {
        upgrader.allowFallback("broken.example")
        assertEquals(
            "https://working.example/path",
            upgrader.upgrade("http://working.example/path"),
        )
    }

    @Test
    fun `reset clears remembered failures`() {
        upgrader.allowFallback("legacy.example.org")
        upgrader.reset()
        assertFalse(upgrader.hasFailed("legacy.example.org"))
        assertEquals(
            "https://legacy.example.org/",
            upgrader.upgrade("http://legacy.example.org/"),
        )
    }
}
