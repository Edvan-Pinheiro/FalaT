package com.edvan.falat.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CrashLoggerTest {

    @Rule
    @JvmField
    val tempFolder = TemporaryFolder()

    @Test
    fun logsRecordAndClearCleanly() {
        val logFile = tempFolder.newFile("crash.txt").apply { delete() }
        val logger = CrashLogger(logFile)

        logger.recordInfo("ModelManager", "FD zero-copy active")
        logger.recordError("Decoder", IllegalStateException("Bad stream"))

        val content = logger.readLogs()
        assertTrue(content.contains("FD zero-copy active"))
        assertTrue(content.contains("Bad stream"))

        logger.clear()
        assertFalse(logFile.exists())
        assertTrue(logger.readLogs().isEmpty())
    }
}
