package com.edvan.falat.system

import android.app.ActivityManager
import android.content.Context
import android.os.Debug
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Snapshot of real process RAM usage (in MiB) measured safely off the UI thread. */
data class ProcessMemorySnapshot(
    val pssMb: Int,
    val rssMb: Int
) {
    val displayMb: Int
        get() = if (pssMb > 0) pssMb else rssMb
}

/** Reads real Android PSS (`Debug.MemoryInfo`), `/proc/self/status` VmRSS, and `ActivityManager.MemoryInfo` on `Dispatchers.IO`. */
object ProcessMemoryReader {

    suspend fun readSnapshot(): ProcessMemorySnapshot = withContext(Dispatchers.IO) {
        readSnapshotBlocking()
    }

    /** Combined process RAM usage + system MemoryInfo evaluation off the main thread. */
    suspend fun readTelemetry(context: Context): RamBadgeEvaluation = withContext(Dispatchers.IO) {
        val snapshot = readSnapshotBlocking()
        val systemInfo = readSystemMemoryInfoBlocking(context)
        RamHealthClassifier.classify(snapshot, systemInfo)
    }

    private fun readSnapshotBlocking(): ProcessMemorySnapshot {
        val pssKb = runCatching {
            val info = Debug.MemoryInfo()
            Debug.getMemoryInfo(info)
            info.totalPss.coerceAtLeast(0)
        }.getOrDefault(0)

        val rssKb = runCatching {
            File("/proc/self/status").bufferedReader().useLines { lines ->
                parseVmRssKbFromLines(lines)
            }
        }.getOrDefault(0)

        return ProcessMemorySnapshot(
            pssMb = kbToRoundedMb(pssKb),
            rssMb = kbToRoundedMb(rssKb)
        )
    }

    internal fun readSystemMemoryInfoBlocking(context: Context): SystemMemoryInfo? = runCatching {
        val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return@runCatching null
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        SystemMemoryInfo(
            availMb = bytesToMb(memInfo.availMem),
            totalMb = bytesToMb(memInfo.totalMem),
            thresholdMb = bytesToMb(memInfo.threshold),
            lowMemory = memInfo.lowMemory
        )
    }.getOrNull()

    internal fun bytesToMb(bytes: Long): Long =
        if (bytes <= 0L) 0L else bytes / BYTES_PER_MIB

    internal fun kbToRoundedMb(kb: Int): Int =
        if (kb <= 0) 0 else ((kb + 512) / 1024).coerceAtLeast(1)

    internal fun parseVmRssKb(statusText: String): Int =
        parseVmRssKbFromLines(statusText.lineSequence())

    private fun parseVmRssKbFromLines(lines: Sequence<String>): Int {
        for (line in lines) {
            if (line.startsWith("VmRSS:")) {
                val digits = line.substringAfter(':').trim().substringBefore(' ')
                return digits.toIntOrNull()?.coerceAtLeast(0) ?: 0
            }
        }
        return 0
    }

    private const val BYTES_PER_MIB = 1024L * 1024L
}
