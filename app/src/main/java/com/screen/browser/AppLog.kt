package com.screen.browser

import android.util.Log
import com.screen.browser.browser.UrlUtils
import java.time.LocalTime
import java.time.format.DateTimeFormatter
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
    }
}
