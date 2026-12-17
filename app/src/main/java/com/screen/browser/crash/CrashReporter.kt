package com.screen.browser.crash

import android.content.Context
import android.os.Build
import com.screen.browser.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.system.exitProcess
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CrashReport(
    val file: File,
    val time: String,
    val summary: String,
)

internal class CrashStore(private val directory: File) {

    private val timeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    fun list(): List<CrashReport> = crashFiles().map(::toReport)

    fun record(thread: Thread, throwable: Throwable): List<CrashReport> {
        runCatching {
            directory.mkdirs()
            val now = System.currentTimeMillis()
            val reportFile = uniqueFile(now)
            reportFile.writeText(
                buildString {
                    appendLine("5cr33n crash report")
                    appendLine("Time: ${formatTime(now)}")
                    appendLine("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
                    appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
                    appendLine("Locale: ${Locale.getDefault().toLanguageTag()}")
                    appendLine("Thread: ${thread.name} (id=${thread.id})")
                    appendLine("$SUMMARY_PREFIX${throwable.javaClass.name}: ${throwable.message.orEmpty()}")
                    appendLine()
                    appendLine(stackTrace(throwable))
                },
            )
            trim()
        }
        return list()
    }

    fun clear() {
        crashFiles().forEach { file -> runCatching { file.delete() } }
    }

    private fun uniqueFile(timestamp: Long): File {
        var file = File(directory, "crash-$timestamp.txt")
        var suffix = 1
        while (file.exists()) {
            file = File(directory, "crash-$timestamp-$suffix.txt")
            suffix += 1
        }
        return file
    }

    private fun trim() {
        crashFiles().drop(MAX_REPORTS).forEach { file -> runCatching { file.delete() } }
    }

    private fun crashFiles(): List<File> =
        directory.listFiles { file ->
            file.isFile && file.name.startsWith("crash-") && file.name.endsWith(".txt")
        }?.sortedByDescending { it.lastModified() }.orEmpty()

    private fun toReport(file: File): CrashReport {
        val summary = runCatching {
            file.useLines { lines ->
                lines.firstOrNull { it.startsWith(SUMMARY_PREFIX) }
            }
        }.getOrNull()?.removePrefix(SUMMARY_PREFIX) ?: "Unknown crash"
        return CrashReport(
            file = file,
            time = formatTime(file.lastModified()),
            summary = summary,
        )
    }

    private fun formatTime(timestamp: Long): String =
        Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).format(timeFormatter)

    private fun stackTrace(throwable: Throwable): String {
        val writer = StringWriter()
        PrintWriter(writer).use { throwable.printStackTrace(it) }
        return writer.toString()
    }

    private companion object {
        const val MAX_REPORTS = 10
        const val SUMMARY_PREFIX = "Exception: "
    }
}

object CrashReporter {

    private var store: CrashStore? = null
    private val _reports = MutableStateFlow<List<CrashReport>>(emptyList())
    val reports: StateFlow<List<CrashReport>> = _reports.asStateFlow()

    fun install(context: Context) {
        if (store != null) return
        val crashStore = CrashStore(File(context.filesDir, "crashes"))
        store = crashStore
        _reports.value = crashStore.list()

        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { _reports.value = crashStore.record(thread, throwable) }
            if (previousHandler != null) {
                previousHandler.uncaughtException(thread, throwable)
            } else {
                throwable.printStackTrace()
                android.os.Process.killProcess(android.os.Process.myPid())
                exitProcess(10)
            }
        }
    }

    fun refresh() {
        store?.let { _reports.value = it.list() }
    }

    fun clear() {
        store?.clear()
        _reports.value = emptyList()
    }
}
