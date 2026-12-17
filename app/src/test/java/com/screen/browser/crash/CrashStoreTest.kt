package com.screen.browser.crash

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
class CrashStoreTest {

    private lateinit var directory: File
    private lateinit var store: CrashStore

    @Before
    fun setUp() {
        directory = File.createTempFile("5cr33n-crashes", "").apply {
            delete()
            mkdirs()
        }
        store = CrashStore(directory)
    }

    @After
    fun tearDown() {
        directory.deleteRecursively()
    }

    @Test
    fun `records a crash report with device and exception details`() {
        val reports = store.record(Thread.currentThread(), IllegalStateException("boom"))

        assertEquals(1, reports.size)
        val report = reports.single()
        assertTrue(report.file.exists())
        assertTrue(report.summary.contains("IllegalStateException: boom"))

        val text = report.file.readText()
        assertTrue(text.contains("5cr33n crash report"))
        assertTrue(text.contains("Version:"))
        assertTrue(text.contains("Android:"))
        assertTrue(text.contains("Thread: ${Thread.currentThread().name}"))
        assertTrue(text.contains("IllegalStateException: boom"))
    }

    @Test
    fun `keeps only the ten newest reports`() {
        repeat(12) { index ->
            store.record(Thread.currentThread(), IllegalStateException("boom $index"))
        }

        assertEquals(10, store.list().size)
    }

    @Test
    fun `clear removes all reports`() {
        store.record(Thread.currentThread(), IllegalStateException("boom"))
        assertFalse(store.list().isEmpty())

        store.clear()

        assertTrue(store.list().isEmpty())
    }
}
