package com.edvan.falat.system

import com.edvan.falat.engine.CpuTopology
import org.junit.Assert.assertEquals
import org.junit.Test

class CpuTopologyAndMemoryTest {

    @Test
    fun parsesVmRssFromProcStatusCleanly() {
        val sample = """
            Name:   com.edvan.falat
            VmSize:  2148900 kB
            VmRSS:     63488 kB
            Threads:        24
        """.trimIndent()
        val kb = ProcessMemoryReader.parseVmRssKb(sample)
        assertEquals(63488, kb)
        assertEquals(62, ProcessMemoryReader.kbToRoundedMb(kb))
    }

    @Test
    fun selectsFastCoresOnBigLittleAndFallsBackSafely() {
        // Unreadable sysfs falls back cleanly to 4 threads
        assertEquals(4, CpuTopology.selectFastClusterThreadCount(emptyList(), fallbackProcessors = 8))

        // Tri-cluster flagship SoC (1x3.2 GHz + 4x2.8 GHz + 3x2.0 GHz -> 5 fast cores)
        val flagship = listOf(2_000_000L, 2_000_000L, 2_000_000L, 2_800_000L, 2_800_000L, 2_800_000L, 2_800_000L, 3_200_000L)
        assertEquals(5, CpuTopology.selectFastClusterThreadCount(flagship, fallbackProcessors = 8))

        // 2+6 midrange big.LITTLE (6x1.8 GHz + 2x2.4 GHz -> 2 fast cores)
        val midrange = listOf(1_800_000L, 1_800_000L, 1_800_000L, 1_800_000L, 1_800_000L, 1_800_000L, 2_400_000L, 2_400_000L)
        assertEquals(2, CpuTopology.selectFastClusterThreadCount(midrange, fallbackProcessors = 8))

        // Uniform 8-core CPU caps cleanly at 4
        val uniform = List(8) { 2_200_000L }
        assertEquals(4, CpuTopology.selectFastClusterThreadCount(uniform, fallbackProcessors = 8))
    }
}
