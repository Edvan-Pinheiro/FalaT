package com.edvan.falat.engine

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.edvan.falat.FalaTApp
import com.edvan.falat.data.CrashLogger
import com.edvan.falat.data.DictationSource
import com.edvan.falat.data.DictationState
import com.edvan.falat.data.SpeechPreferences
import com.edvan.falat.data.TranscriptHistoryRepo
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AudioChunkerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun splitFloatRangesHandlesLongAudioOverThreeMinutesAtPauseBoundaries() {
        val sampleRate = AudioChunker.SAMPLE_RATE
        val durationSec = 200 // > 3 minutes (far above old 90s ceiling)
        val totalSamples = durationSec * sampleRate
        val pcm = FloatArray(totalSamples) { i ->
            val sec = i / sampleRate.toDouble()
            // Create clear quiet pauses around 27.5s, 56.0s, 84.0s, 112.0s, etc.
            val mod = sec % 28.0
            if (mod in 27.0..27.8) 0.0f else (0.5 * sin(2.0 * Math.PI * 440.0 * sec)).toFloat()
        }

        val ranges = AudioChunker.splitFloatRanges(pcm)
        assertTrue("Expected >= 7 chunks for 200s speech, got ${ranges.size}", ranges.size >= 7)
        assertEquals(0, ranges.first().first)
        assertEquals(totalSamples - 1, ranges.last().last)

        for (i in ranges.indices) {
            val len = ranges[i].last - ranges[i].first + 1
            assertTrue("Chunk $i exceeded 30s limit: $len samples", len <= AudioChunker.DEFAULT_MAX_CHUNK_SAMPLES)
            if (i + 1 < ranges.size) {
                assertEquals("Ranges must be contiguous", ranges[i].last + 1, ranges[i + 1].first)
            }
        }
    }

    @Test
    fun streamPcm16FileChunksReadsLongUnlimitedRecordingWithoutMemoryTruncation() = runBlocking {
        val durationSec = 110 // > 90s old cap
        val totalSamples = durationSec * AudioChunker.SAMPLE_RATE
        val pcmFile = tempFolder.newFile("long_speech.pcm")

        // Write 110s PCM16 little-endian file directly in bounded batches
        val shortBuf = ShortArray(AudioChunker.SAMPLE_RATE)
        val byteScratch = ByteBuffer.allocate(shortBuf.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        FileOutputStream(pcmFile).use { fos ->
            for (sec in 0 until durationSec) {
                val quiet = (sec == 27 || sec == 55 || sec == 83)
                for (k in shortBuf.indices) {
                    shortBuf[k] = if (quiet) 0 else 4000
                }
                byteScratch.clear()
                byteScratch.asShortBuffer().put(shortBuf)
                fos.write(byteScratch.array(), 0, shortBuf.size * 2)
            }
        }

        val observedSizes = ArrayList<Int>()
        AudioChunker.streamPcm16FileChunks(pcmFile) { chunk, _ ->
            assertTrue(chunk.size <= AudioChunker.DEFAULT_MAX_CHUNK_SAMPLES)
            observedSizes.add(chunk.size)
        }

        assertTrue("Expected multi-chunk stream for 110s file, got $observedSizes", observedSizes.size >= 4)
        assertEquals(totalSamples, observedSizes.sum())
    }

    @Test
    fun joinTranscriptSegmentsConcatenatesChunksFluently() {
        val merged = AudioChunker.joinTranscriptSegments(
            listOf("  Olá pessoal,  ", "", "   ", "tudo bem com vocês.", "Mensagem longa finalizada! ")
        )
        assertEquals("Olá pessoal, tudo bem com vocês. Mensagem longa finalizada!", merged)
    }

    @Test
    fun coordinatorTranscribesLongDiskAudioSequentiallyAndCleansTempFile() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<FalaTApp>()
        val tempPcm = tempFolder.newFile("unlimited_dictation.pcm")
        val totalSeconds = 95 // Exceeds former 90s limit
        val bytesPerSec = AudioChunker.SAMPLE_RATE * 2
        val onesChunk = ByteArray(bytesPerSec) { idx -> if (idx % 2 == 0) 0x10 else 0x05 }
        FileOutputStream(tempPcm).use { fos ->
            repeat(totalSeconds) { fos.write(onesChunk) }
        }

        val chunkCalls = ArrayList<Pair<Int, Boolean>>()
        var unloadCalled = false
        val loadedFlow = MutableStateFlow(false)
        val fakeEngine = object : SpeechEngineApi {
            override val isAsrLoadedFlow: StateFlow<Boolean> = loadedFlow
            override suspend fun warmupVad() = true
            override suspend fun ensureAsrReady(): Boolean {
                loadedFlow.value = true
                return true
            }
            override fun resetVadStream() = Unit
            override fun feedVadChunk(pcm16k: FloatArray, threshold: Float) = VadChunkResult(0, 0)
            override suspend fun transcribe(
                pcm16k: FloatArray,
                languageCode: String?,
                styleClean: Boolean,
                keepInRam: Boolean
            ): Result<String> {
                loadedFlow.value = true
                val idx = chunkCalls.size + 1
                chunkCalls.add(pcm16k.size to keepInRam)
                return Result.success("Trecho $idx")
            }

            override fun abortCurrentTranscription() = Unit
            override fun unloadAsr() {
                unloadCalled = true
                loadedFlow.value = false
            }
        }

        val coordinator = DictationCoordinator(
            context = ctx,
            preferences = SpeechPreferences(ctx),
            historyRepo = TranscriptHistoryRepo(tempFolder.newFile("hist.json")),
            crashLogger = CrashLogger(tempFolder.newFile("crash.log")),
            engine = fakeEngine
        )

        coordinator.transcribeCapturedAudioForTest(
            source = DictationSource.VOICE_KEYBOARD,
            captured = AudioCaptureController.CapturedAudio(
                pcmFile = tempPcm,
                inMemoryPcm = null,
                sampleCount = (totalSeconds * AudioChunker.SAMPLE_RATE).toLong()
            )
        )

        // Wait up to 3s for coroutine completion
        var attempts = 0
        while (coordinator.state.value !is DictationState.Completed && attempts < 60) {
            delay(50)
            attempts++
        }

        val finalState = coordinator.state.value
        assertTrue("Expected Completed state, got $finalState", finalState is DictationState.Completed)
        finalState as DictationState.Completed
        assertTrue("Expected >= 4 chunks transcribed without 90s cap", chunkCalls.size >= 4)
        assertTrue(chunkCalls.all { (_, keepInRam) -> keepInRam })
        assertEquals("Trecho 1 Trecho 2 Trecho 3 Trecho 4", finalState.text)
        assertFalse("Temp PCM file must be deleted after completion", tempPcm.exists())
        assertTrue("Unload should trigger when default keepModelInRam is false", unloadCalled)
    }

    @Test
    fun coordinatorMapsTechnicalEngineFailuresCleanlyAndSilencesCancellation() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SpeechPreferences(ctx)
        prefs.setAppLanguage("pt")

        val loadedFlow = MutableStateFlow(false)
        var nextResult: Result<String> = Result.failure(
            IllegalStateException("transcribe_run failed: output truncated: decode hit the context limit")
        )
        val fakeEngine = object : SpeechEngineApi {
            override val isAsrLoadedFlow: StateFlow<Boolean> = loadedFlow
            override suspend fun warmupVad() = true
            override suspend fun ensureAsrReady() = true
            override fun resetVadStream() = Unit
            override fun feedVadChunk(pcm16k: FloatArray, threshold: Float) = VadChunkResult(0, 0)
            override suspend fun transcribe(
                pcm16k: FloatArray,
                languageCode: String?,
                styleClean: Boolean,
                keepInRam: Boolean
            ): Result<String> = nextResult
            override fun abortCurrentTranscription() = Unit
            override fun unloadAsr() = Unit
        }

        val crashLogFile = tempFolder.newFile("err_crash.log")
        val coordinator = DictationCoordinator(
            context = ctx,
            preferences = prefs,
            historyRepo = TranscriptHistoryRepo(tempFolder.newFile("err_hist.json")),
            crashLogger = CrashLogger(crashLogFile),
            engine = fakeEngine
        )
        var waited = 0
        while (coordinator.config.value.appLanguage != "pt" && waited < 120) {
            shadowOf(Looper.getMainLooper()).idle()
            delay(25)
            waited++
        }
        assertEquals("pt", coordinator.config.value.appLanguage)

        val pcm = FloatArray(AudioChunker.SAMPLE_RATE * 2) { 0.1f }
        coordinator.transcribeCapturedAudioForTest(
            source = DictationSource.VOICE_KEYBOARD,
            captured = AudioCaptureController.CapturedAudio(null, pcm, pcm.size.toLong())
        )
        var attempts = 0
        while (coordinator.state.value !is DictationState.Failed && attempts < 120) {
            shadowOf(Looper.getMainLooper()).idle()
            delay(25)
            attempts++
        }
        val failed = coordinator.state.value as DictationState.Failed
        assertEquals("Áudio não compreendido", failed.reason)
        assertFalse(failed.reason.contains("transcribe_run", ignoreCase = true))

        // Cancellation returns quietly to Idle without showing an error banner
        nextResult = Result.failure(kotlinx.coroutines.CancellationException("aborted"))
        coordinator.transcribeCapturedAudioForTest(
            source = DictationSource.FLOATING_BUBBLE,
            captured = AudioCaptureController.CapturedAudio(null, pcm, pcm.size.toLong())
        )
        var cancelWait = 0
        while (coordinator.state.value !is DictationState.Idle && cancelWait < 80) {
            shadowOf(Looper.getMainLooper()).idle()
            delay(25)
            cancelWait++
        }
        assertTrue(coordinator.state.value is DictationState.Idle)

        prefs.setAppLanguage("system")
        shadowOf(Looper.getMainLooper()).idle()
        delay(100)
        shadowOf(Looper.getMainLooper()).idle()
    }
}
