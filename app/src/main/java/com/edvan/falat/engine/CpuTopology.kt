package com.edvan.falat.engine

import java.io.File

/** Detects high-performance Android big.LITTLE cores via cpufreq sysfs with a safe 4-thread fallback. */
object CpuTopology {

    const val SAFE_FALLBACK_THREADS = 4

    fun detectOptimalThreads(
        cpuBaseDir: File = File("/sys/devices/system/cpu"),
        fallbackProcessors: Int = Runtime.getRuntime().availableProcessors()
    ): Int {
        val freqs = readOnlineMaxFreqsKhz(cpuBaseDir)
        return selectFastClusterThreadCount(freqs, fallbackProcessors)
    }

    internal fun readOnlineMaxFreqsKhz(cpuBaseDir: File): List<Long> = runCatching {
        if (!cpuBaseDir.exists() || !cpuBaseDir.isDirectory) return@runCatching emptyList()
        val result = ArrayList<Long>(8)
        for (cpuIdx in 0 until 32) {
            val coreDir = File(cpuBaseDir, "cpu$cpuIdx")
            if (!coreDir.exists()) {
                if (cpuIdx >= 4) break
                continue
            }
            val onlineFile = File(coreDir, "online")
            if (onlineFile.exists()) {
                val online = runCatching { onlineFile.readText().trim() }.getOrNull()
                if (online == "0") continue
            }
            val freqFile = File(coreDir, "cpufreq/cpuinfo_max_freq")
            val freqKhz = runCatching { freqFile.readText().trim().toLong() }.getOrNull()
            if (freqKhz != null && freqKhz > 0L) {
                result.add(freqKhz)
            }
        }
        result
    }.getOrDefault(emptyList())

    internal fun selectFastClusterThreadCount(
        maxFreqsKhz: List<Long>,
        fallbackProcessors: Int
    ): Int {
        if (maxFreqsKhz.isEmpty()) {
            return if (fallbackProcessors >= SAFE_FALLBACK_THREADS || fallbackProcessors <= 0) {
                SAFE_FALLBACK_THREADS
            } else {
                fallbackProcessors.coerceIn(2, SAFE_FALLBACK_THREADS)
            }
        }

        val maxFreq = maxFreqsKhz.max()
        val minFreq = maxFreqsKhz.min()
        val isBigLittle = maxFreq > 0L && minFreq < (maxFreq * 0.90).toLong()
        if (isBigLittle) {
            val threshold = (maxFreq * 0.65).toLong().coerceAtLeast(minFreq + 1L)
            val fastCount = maxFreqsKhz.count { it >= threshold }
            if (fastCount > 0) {
                return fastCount.coerceIn(2, 6)
            }
        }

        return maxFreqsKhz.size.coerceIn(2, SAFE_FALLBACK_THREADS)
    }
}
