package com.edvan.falat.system

import org.junit.Assert.assertEquals
import org.junit.Test

class RamHealthClassifierTest {

    @Test
    fun healthyGreenWhenProcessStableAndSystemHasHeadroom() {
        // Idle process ~102 MB on 4 GB phone with 1.8 GB free
        val idleEval = RamHealthClassifier.classify(
            snapshot = ProcessMemorySnapshot(pssMb = 102, rssMb = 180),
            system = SystemMemoryInfo(availMb = 1800, totalMb = 4096, thresholdMb = 216, lowMemory = false)
        )
        assertEquals(MemoryHealthLevel.HEALTHY, idleEval.level)
        assertEquals("#22C55E", idleEval.level.dotColorHex)
        assertEquals("102 MB", idleEval.labelText)

        // Active ASR model ~510 MB on 8 GB phone with 3.2 GB free remains healthy
        val activeFlagship = RamHealthClassifier.classify(
            snapshot = ProcessMemorySnapshot(pssMb = 510, rssMb = 620),
            system = SystemMemoryInfo(availMb = 3200, totalMb = 8192, thresholdMb = 250, lowMemory = false)
        )
        assertEquals(MemoryHealthLevel.HEALTHY, activeFlagship.level)
        assertEquals("510 MB", activeFlagship.labelText)
    }

    @Test
    fun warningOrangeOnHighProcessPeakOrReducedSystemHeadroom() {
        // High process share (>= 18% of 4 GB = ~740 MB) even before LMK threshold triggers warning
        val highShare = RamHealthClassifier.classify(
            snapshot = ProcessMemorySnapshot(pssMb = 740, rssMb = 820),
            system = SystemMemoryInfo(availMb = 1400, totalMb = 4096, thresholdMb = 216, lowMemory = false)
        )
        assertEquals(MemoryHealthLevel.WARNING, highShare.level)
        assertEquals("#F59E0B", highShare.level.dotColorHex)

        // System headroom tightening (< 16% of 6 GB = ~820 MB free) triggers warning even at moderate app RAM
        val lowHeadroom = RamHealthClassifier.classify(
            snapshot = ProcessMemorySnapshot(pssMb = 480, rssMb = 590),
            system = SystemMemoryInfo(availMb = 820, totalMb = 6144, thresholdMb = 240, lowMemory = false)
        )
        assertEquals(MemoryHealthLevel.WARNING, lowHeadroom.level)
        assertEquals("#F59E0B", lowHeadroom.level.dotColorHex)

        // High absolute spike >= 750 MB triggers warning even on high-RAM phones
        val highPeak = RamHealthClassifier.classify(
            snapshot = ProcessMemorySnapshot(pssMb = 790, rssMb = 850),
            system = SystemMemoryInfo(availMb = 4000, totalMb = 12288, thresholdMb = 300, lowMemory = false)
        )
        assertEquals(MemoryHealthLevel.WARNING, highPeak.level)
    }

    @Test
    fun criticalRedOnLowMemoryFlagOrNearLimitOrExtremeShare() {
        // Android lowMemory flag active
        val sysLowMem = RamHealthClassifier.classify(
            snapshot = ProcessMemorySnapshot(pssMb = 500, rssMb = 610),
            system = SystemMemoryInfo(availMb = 600, totalMb = 6144, thresholdMb = 250, lowMemory = true)
        )
        assertEquals(MemoryHealthLevel.CRITICAL, sysLowMem.level)
        assertEquals("#EF4444", sysLowMem.level.dotColorHex)

        // Available RAM close to kernel threshold
        val nearThreshold = RamHealthClassifier.classify(
            snapshot = ProcessMemorySnapshot(pssMb = 490, rssMb = 560),
            system = SystemMemoryInfo(availMb = 240, totalMb = 4096, thresholdMb = 216, lowMemory = false)
        )
        assertEquals(MemoryHealthLevel.CRITICAL, nearThreshold.level)
        assertEquals("#EF4444", nearThreshold.level.dotColorHex)

        // Tight 2 GB device where model occupies >= 35% of total device RAM
        val tightDeviceShare = RamHealthClassifier.classify(
            snapshot = ProcessMemorySnapshot(pssMb = 740, rssMb = 810),
            system = SystemMemoryInfo(availMb = 650, totalMb = 2048, thresholdMb = 180, lowMemory = false)
        )
        assertEquals(MemoryHealthLevel.CRITICAL, tightDeviceShare.level)
    }

    @Test
    fun fallbackWithoutSystemInfoStillFormatsAndClassifiesCleanly() {
        val unknownZero = RamHealthClassifier.classify(ProcessMemorySnapshot(0, 0), null)
        assertEquals(MemoryHealthLevel.HEALTHY, unknownZero.level)
        assertEquals("-- MB", unknownZero.labelText)

        val fallbackWarn = RamHealthClassifier.classify(ProcessMemorySnapshot(800, 0), null)
        assertEquals(MemoryHealthLevel.WARNING, fallbackWarn.level)

        val fallbackCrit = RamHealthClassifier.classify(ProcessMemorySnapshot(1450, 0), null)
        assertEquals(MemoryHealthLevel.CRITICAL, fallbackCrit.level)
    }
}
