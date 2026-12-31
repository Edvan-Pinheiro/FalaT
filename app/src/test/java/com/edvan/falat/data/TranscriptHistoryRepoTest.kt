package com.edvan.falat.data

import android.os.Build
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.UPSIDE_DOWN_CAKE])
class TranscriptHistoryRepoTest {

    @Rule
    @JvmField
    val tempFolder = TemporaryFolder()

    @Test
    fun addDeleteAndReloadPersistAtomically() {
        val file = tempFolder.newFile("history.json").apply { delete() }
        val repo = TranscriptHistoryRepo(file)

        assertNull(repo.add("   ", "pt", DictationSource.MICROPHONE))
        val first = repo.add("Primeiro teste offline.", "pt", DictationSource.MICROPHONE)
        val second = repo.add("Segundo pela bolha.", "pt", DictationSource.FLOATING_BUBBLE)

        assertEquals(2, repo.entries.value.size)
        assertEquals(second!!.id, repo.entries.value[0].id)
        assertEquals(first!!.id, repo.entries.value[1].id)

        // Reload fresh repository from disk
        val reloaded = TranscriptHistoryRepo(file)
        assertEquals(2, reloaded.entries.value.size)
        assertEquals("Segundo pela bolha.", reloaded.entries.value[0].text)
        assertEquals(DictationSource.FLOATING_BUBBLE, reloaded.entries.value[0].source)

        reloaded.delete(second.id)
        assertEquals(1, reloaded.entries.value.size)

        reloaded.clearAll()
        assertTrue(reloaded.entries.value.isEmpty())
        assertFalse(file.exists())
    }

    @Test
    fun corruptedJsonFileFallsBackSafelyWithoutCrashing() {
        val file = tempFolder.newFile("corrupt.json")
        file.writeText("{not_valid_json")
        val repo = TranscriptHistoryRepo(file)
        assertTrue(repo.entries.value.isEmpty())
    }

    @Test
    fun enforcesHistoryLimitPruningOldestAndDisablesSavingAtZero() {
        val file = tempFolder.newFile("limited_history.json").apply { delete() }
        val repo = TranscriptHistoryRepo(file)

        for (i in 1..8) {
            repo.add("Item $i", "pt", DictationSource.MICROPHONE, maxEntries = 5)
        }
        assertEquals(5, repo.entries.value.size)
        assertEquals("Item 8", repo.entries.value.first().text)
        assertEquals("Item 4", repo.entries.value.last().text)

        repo.enforceLimit(0)
        assertTrue(repo.entries.value.isEmpty())
        assertNull(repo.add("Ignorado com limite zero", "pt", DictationSource.MICROPHONE, maxEntries = 0))
        assertTrue(repo.entries.value.isEmpty())
    }
}
