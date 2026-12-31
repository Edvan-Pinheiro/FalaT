package com.edvan.falat.data

import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Local-only crash and diagnostic logger stored strictly inside app private files. */
class CrashLogger(private val logFile: File) {

    private val lock = Any()

    fun installUncaughtHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            recordError("UncaughtException[${thread.name}]", throwable)
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun recordInfo(tag: String, message: String) {
        appendLine("I/$tag: $message")
    }

    fun recordError(tag: String, throwable: Throwable?) {
        val stack = if (throwable != null) {
            StringWriter().also { sw -> throwable.printStackTrace(PrintWriter(sw)) }.toString()
        } else {
            "(no stacktrace)"
        }
        appendLine("E/$tag: $stack")
    }

    fun readLogs(): String = synchronized(lock) {
        if (!logFile.exists()) "" else runCatching { logFile.readText(Charsets.UTF_8) }.getOrDefault("")
    }

    fun clear() {
        synchronized(lock) {
            if (logFile.exists()) logFile.delete()
        }
    }

    private fun appendLine(content: String) {
        synchronized(lock) {
            runCatching {
                val parent = logFile.parentFile ?: return
                if (!parent.exists()) parent.mkdirs()
                val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                val entry = "[$stamp] $content\n"
                if (logFile.exists() && logFile.length() > MAX_BYTES) {
                    val tail = logFile.readText(Charsets.UTF_8).takeLast(MAX_BYTES / 2)
                    logFile.writeText(tail + entry, Charsets.UTF_8)
                } else {
                    logFile.appendText(entry, Charsets.UTF_8)
                }
            }
        }
    }

    companion object {
        private const val MAX_BYTES = 64 * 1024
    }
}
