package com.screen.browser

import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppLogTest {

    private lateinit var captureFile: File

    @Before
    fun setUp() {
        AppLog.clear()
        AppLog.setCaptureEnabled(false)
        captureFile = File.createTempFile("5cr33n-debug", ".log").apply { delete() }
        AppLog.configureCapture(captureFile)
    }

    @After
    fun tearDown() {
        AppLog.setCaptureEnabled(false)
        AppLog.clearCapturedLog()
        captureFile.delete()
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

    @Test
    fun `writes entries to the capture file when enabled`() {
        AppLog.setCaptureEnabled(true)
        AppLog.d("captured event")

        await { captureFile.exists() && captureFile.readText().contains("captured event") }

        val text = captureFile.readText()
        assertTrue(text.contains("log capture started"))
        assertTrue(text.contains("D captured event"))
        assertTrue(AppLog.hasCapturedLog.value)
    }

    @Test
    fun `clear captured log removes the file`() {
        AppLog.setCaptureEnabled(true)
        AppLog.d("captured event")
        await { captureFile.exists() }

        AppLog.clearCapturedLog()
        await { !captureFile.exists() && !AppLog.hasCapturedLog.value }

        assertFalse(captureFile.exists())
        assertFalse(AppLog.hasCapturedLog.value)
    }

    private fun await(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 2_000
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return
            Thread.sleep(20)
        }
        assertTrue(condition())
    }
}
