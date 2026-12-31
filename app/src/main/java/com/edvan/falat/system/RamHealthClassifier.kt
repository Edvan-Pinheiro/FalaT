package com.edvan.falat.system

/** Honest real-time RAM pressure levels combining process PSS/RSS with system MemoryInfo. */
enum class MemoryHealthLevel(
    val dotColorHex: String,
    val backgroundColorHex: String,
    val borderColorHex: String,
    val textColorHex: String
) {
    HEALTHY(
        dotColorHex = "#22C55E",
        backgroundColorHex = "#1A22C55E",
        borderColorHex = "#5922C55E",
        textColorHex = "#BBF7D0"
    ),
    WARNING(
        dotColorHex = "#F59E0B",
        backgroundColorHex = "#1EF59E0B",
        borderColorHex = "#66F59E0B",
        textColorHex = "#FDE68A"
    ),
    CRITICAL(
        dotColorHex = "#EF4444",
        backgroundColorHex = "#21EF4444",
        borderColorHex = "#6BEF4444",
        textColorHex = "#FECACA"
    )
}

/** System-wide RAM telemetry extracted from [android.app.ActivityManager.MemoryInfo] in MiB. */
data class SystemMemoryInfo(
    val availMb: Long,
    val totalMb: Long,
    val thresholdMb: Long,
    val lowMemory: Boolean
)

/** Evaluated process RAM state ready for compact badge presentation. */
data class RamBadgeEvaluation(
    val processMb: Int,
    val level: MemoryHealthLevel
) {
    val labelText: String
        get() = if (processMb > 0) "$processMb MB" else "-- MB"
}

/** Pure, deterministic RAM health classifier for FalaT's IME status badge. */
object RamHealthClassifier {

    fun classify(
        snapshot: ProcessMemorySnapshot,
        system: SystemMemoryInfo?
    ): RamBadgeEvaluation {
        val processMb = snapshot.displayMb.coerceAtLeast(0)
        val level = evaluateLevel(processMb, system)
        return RamBadgeEvaluation(processMb = processMb, level = level)
    }

    private fun evaluateLevel(processMb: Int, system: SystemMemoryInfo?): MemoryHealthLevel {
        if (system == null || system.totalMb <= 0L) {
            return when {
                system?.lowMemory == true || processMb >= CRITICAL_ABS_PROCESS_MB -> MemoryHealthLevel.CRITICAL
                processMb >= WARNING_ABS_PROCESS_MB -> MemoryHealthLevel.WARNING
                else -> MemoryHealthLevel.HEALTHY
            }
        }

        val total = system.totalMb.toFloat()
        val avail = system.availMb.coerceAtLeast(0L).toFloat()
        val threshold = system.thresholdMb.coerceAtLeast(0L).toFloat()

        val availRatio = avail / total
        val processShare = processMb.toFloat() / total
        val criticalAvailFloorMb = maxOf(threshold * 1.25f, CRITICAL_AVAIL_FLOOR_MB)
        val warningAvailFloorMb = maxOf(threshold * 2.20f, WARNING_AVAIL_FLOOR_MB)

        return when {
            system.lowMemory ||
                (avail > 0f && (avail <= criticalAvailFloorMb || availRatio < CRITICAL_AVAIL_RATIO)) ||
                processShare >= CRITICAL_PROCESS_SHARE ||
                processMb >= CRITICAL_ABS_PROCESS_MB -> MemoryHealthLevel.CRITICAL

            (avail > 0f && (avail <= warningAvailFloorMb || availRatio < WARNING_AVAIL_RATIO)) ||
                processShare >= WARNING_PROCESS_SHARE ||
                processMb >= WARNING_ABS_PROCESS_MB -> MemoryHealthLevel.WARNING

            else -> MemoryHealthLevel.HEALTHY
        }
    }

    private const val CRITICAL_AVAIL_FLOOR_MB = 220f
    private const val WARNING_AVAIL_FLOOR_MB = 520f
    private const val CRITICAL_AVAIL_RATIO = 0.08f
    private const val WARNING_AVAIL_RATIO = 0.16f
    private const val CRITICAL_PROCESS_SHARE = 0.35f
    private const val WARNING_PROCESS_SHARE = 0.18f
    private const val WARNING_ABS_PROCESS_MB = 750
    private const val CRITICAL_ABS_PROCESS_MB = 1400
}
