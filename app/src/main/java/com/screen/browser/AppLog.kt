package com.screen.browser

import android.util.Log
import com.screen.browser.browser.UrlUtils
import java.io.File
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DebugLogEntry(
    val time: String,
    val level: String,
    val message: String,
)

object AppLog {
    const val TAG = "5cr33n"

    private const val MAX_ENTRIES = 500
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")

    private val _entries = MutableStateFlow<List<DebugLogEntry>>(emptyList())
    val entries: StateFlow<List<DebugLogEntry>> = _entries.asStateFlow()

    private val _hasCapturedLog = MutableStateFlow(false)
    val hasCapturedLog: StateFlow<Boolean> = _hasCapturedLog.asStateFlow()

    private val captureExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "5cr33n-log-capture").apply { isDaemon = true }
    }
    @Volatile private var captureFile: File? = null
    @Volatile private var captureEnabled = false

    fun configureCapture(file: File) {
        captureFile = file
        _hasCapturedLog.value = file.exists() && file.length() > 0
    }

    fun setCaptureEnabled(enabled: Boolean) {
        if (captureEnabled == enabled) return
        if (!enabled) appendCapture("--- log capture stopped ---")
        captureEnabled = enabled
        if (enabled) appendCapture("--- log capture started ---")
    }

    fun capturedLogFile(): File? = captureFile

    fun clearCapturedLog() {
        val file = captureFile ?: return
        captureExecutor.execute {
            runCatching { file.delete() }
            _hasCapturedLog.value = false
        }
    }

    fun urlForLog(url: String): String =
        UrlUtils.hostOf(url) ?: url.substringBefore('?').take(80)

    fun d(message: String) {
        if (!BuildConfig.DEBUG) return
        Log.d(TAG, message)
        record("D", message)
    }

    fun w(message: String, throwable: Throwable? = null) {
        if (!BuildConfig.DEBUG) return
        Log.w(TAG, message, throwable)
        record("W", message, throwable)
    }

    fun e(message: String, throwable: Throwable? = null) {
        if (!BuildConfig.DEBUG) return
        Log.e(TAG, message, throwable)
        record("E", message, throwable)
    }

    fun clear() {
        _entries.value = emptyList()
    }

    private fun record(level: String, message: String, throwable: Throwable? = null) {
        val detail = throwable?.let {
            " (${it.javaClass.simpleName}: ${it.message.orEmpty()})"
        }.orEmpty()
        val entry = DebugLogEntry(
            time = LocalTime.now().format(timeFormatter),
            level = level,
            message = message + detail,
        )
        _entries.update { current -> (current + entry).takeLast(MAX_ENTRIES) }
        appendCapture("$level ${entry.message}")
    }

    private fun appendCapture(message: String) {
        if (!captureEnabled) return
        val file = captureFile ?: return
        val line = "${LocalTime.now().format(timeFormatter)} $message"
        captureExecutor.execute {
            runCatching {
                file.parentFile?.mkdirs()
                file.appendText(line + "\n")
                _hasCapturedLog.value = true
            }
        }
    }
}
