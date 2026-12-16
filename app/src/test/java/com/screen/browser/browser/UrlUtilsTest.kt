package com.screen.browser.browser

import com.screen.browser.data.SearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlUtilsTest {

    private val engine = SearchEngine.DuckDuckGo

    @Test
    fun `bare domain becomes an https url`() {
        assertEquals("https://example.com", UrlUtils.toUrlOrSearch("example.com", engine))
    }

    @Test
    fun `full urls are preserved`() {
        assertEquals(
            "https://example.com/path?q=1",
            UrlUtils.toUrlOrSearch("https://example.com/path?q=1", engine),
        )
    }

    @Test
    fun `domain with path becomes an https url`() {
        assertEquals(
            "https://duckduckgo.com/?q=privacy",
            UrlUtils.toUrlOrSearch("duckduckgo.com/?q=privacy", engine),
        )
    }

    @Test
    fun `ip address becomes an https url`() {
        assertEquals("https://192.168.1.1", UrlUtils.toUrlOrSearch("192.168.1.1", engine))
    }

    @Test
    fun `plain words become a search query`() {
        val result = UrlUtils.toUrlOrSearch("private browser", engine)
        assertTrue(result.startsWith(engine.queryUrl))
        assertTrue(result.contains("private"))
    }

    @Test
    fun `unknown tld is treated as a search`() {
        assertFalse(UrlUtils.looksLikeUrl("example.zzz"))
        assertTrue(
            UrlUtils.toUrlOrSearch("example.zzz", engine).startsWith(engine.queryUrl),
        )
    }

    @Test
    fun `whitespace always means search`() {
        assertFalse(UrlUtils.looksLikeUrl("not a url.com"))
    }

    @Test
    fun `only http and https are web urls`() {
        assertTrue(UrlUtils.isWebUrl("https://example.com"))
        assertTrue(UrlUtils.isWebUrl("http://example.com/path"))
        assertFalse(UrlUtils.isWebUrl("file:///data/local/tmp/page.html"))
        assertFalse(UrlUtils.isWebUrl("javascript:alert(1)"))
        assertFalse(UrlUtils.isWebUrl("data:text/html,hello"))
    }

    @Test
    fun `file urls are not treated as navigable`() {
        assertFalse(UrlUtils.looksLikeUrl("file:///data/local/tmp/page.html"))
        assertTrue(
            UrlUtils.toUrlOrSearch("file:///data/local/tmp/page.html", engine)
                .startsWith(engine.queryUrl),
        )
    }

    @Test
    fun `display url strips scheme and www`() {
        assertEquals("example.com/path", UrlUtils.displayUrl("https://www.example.com/path/"))
    }

    @Test
    fun `host is extracted for display`() {
        assertEquals("example.com", UrlUtils.hostOf("https://www.example.com/a/b"))
    }
}
