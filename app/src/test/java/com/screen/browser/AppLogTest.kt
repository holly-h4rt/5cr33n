package com.screen.browser

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppLogTest {

    @Before
    fun setUp() {
        AppLog.clear()
    }

    @After
    fun tearDown() {
        AppLog.clear()
    }

    @Test
    fun `records debug entries for the in-app log`() {
        AppLog.d("hello")

        val entry = AppLog.entries.value.single()
        assertEquals("D", entry.level)
        assertEquals("hello", entry.message)
        assertTrue(entry.time.isNotBlank())
    }

    @Test
    fun `clear removes all entries`() {
        AppLog.d("hello")
        AppLog.clear()

        assertTrue(AppLog.entries.value.isEmpty())
    }

    @Test
    fun `keeps only the most recent entries`() {
        repeat(510) { AppLog.d("event $it") }

        val entries = AppLog.entries.value
        assertEquals(500, entries.size)
        assertEquals("event 509", entries.last().message)
    }
}
