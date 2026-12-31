package com.edvan.falat.engine

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.edvan.falat.data.CrashLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/** Captures unlimited-duration 16 kHz mono PCM to a temp disk buffer (low RAM) with Silero VAD. */
class AudioCaptureController(
    private val engine: SpeechEngineApi,
    private val logger: CrashLogger,
    private val tempDir: File? = null
) {
    /** Encapsulates completed live audio either streamed on disk or held in memory for tests. */
    data class CapturedAudio(
        val pcmFile: File?,
        val inMemoryPcm: FloatArray?,
        val sampleCount: Long
    )

    private val isCapturing = AtomicBoolean(false)
    private val totalSamples = AtomicLong(0L)
    private var captureJob: Job? = null
    private var activeTempFile: File? = null
    private val fallbackChunks = ArrayList<ShortArray>()
    private val chunkLock = Any()

    val capturing: Boolean
        get() = isCapturing.get()

    @SuppressLint("MissingPermission")
    fun start(
        scope: CoroutineScope,
        vadAutoStopEnabled: Boolean,
        vadSilenceMs: Int,
        onLevel: (level: Float, speechDetected: Boolean, elapsedMs: Long) -> Unit,
        onAutoStopped: (audio: CapturedAudio) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!isCapturing.compareAndSet(false, true)) return

        totalSamples.set(0L)
        synchronized(chunkLock) {
            fallbackChunks.clear()
        }

        val sessionFile = tempDir?.let { dir ->
            runCatching {
                dir.mkdirs()
                File.createTempFile("falat_cap_", ".pcm", dir)
            }.getOrNull()
        }
        activeTempFile = sessionFile

        captureJob = scope.launch(Dispatchers.IO) {
            var recorder: AudioRecord? = null
            var fileStream: BufferedOutputStream? = null
            var rawByteScratch = ByteArray(0)
            var handedOffToConsumer = false
            var captureFailed = false

            try {
                if (sessionFile != null) {
                    fileStream = BufferedOutputStream(FileOutputStream(sessionFile), STREAM_BUFFER_BYTES)
                }

                if (vadAutoStopEnabled) {
                    engine.warmupVad()
                    engine.resetVadStream()
                }

                val minBufBytes = AudioRecord.getMinBufferSize(
                    AudioResampler.TARGET_SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val readSamples = VAD_FRAME_SAMPLES * 2 // 1024 samples = 64 ms chunks
                val bufBytes = (minBufBytes.coerceAtLeast(readSamples * 4)).coerceAtLeast(8192)

                val rec = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    AudioResampler.TARGET_SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufBytes
                )
                if (rec.state != AudioRecord.STATE_INITIALIZED) {
                    rec.release()
                    captureFailed = true
                    activeTempFile = null
                    isCapturing.set(false)
                    onError("Microfone indisponível neste momento.")
                    return@launch
                }
                recorder = rec
                rec.startRecording()

                val buf = ShortArray(readSamples)
                val startedAt = System.currentTimeMillis()
                var speechSeen = false
                var trailingSilenceMs = 0L

                while (isActive && isCapturing.get()) {
                    val read = rec.read(buf, 0, buf.size)
                    if (read <= 0) {
                        if (read < 0) break
                        continue
                    }

                    if (fileStream != null) {
                        val neededBytes = read * 2
                        if (rawByteScratch.size < neededBytes) {
                            rawByteScratch = ByteArray(neededBytes)
                        }
                        var bIdx = 0
                        for (i in 0 until read) {
                            val s = buf[i].toInt()
                            rawByteScratch[bIdx++] = (s and 0xFF).toByte()
                            rawByteScratch[bIdx++] = ((s ushr 8) and 0xFF).toByte()
                        }
                        fileStream.write(rawByteScratch, 0, neededBytes)
                    } else {
                        val copy = buf.copyOf(read)
                        synchronized(chunkLock) {
                            fallbackChunks.add(copy)
                        }
                    }
                    totalSamples.addAndGet(read.toLong())

                    val level = AudioResampler.normalizedLevel(buf, read)
                    val elapsedMs = System.currentTimeMillis() - startedAt

                    var chunkHasSpeech = level > 0.08f
                    if (vadAutoStopEnabled) {
                        val floats = AudioResampler.pcm16MonoToFloat(buf, read)
                        val vadRes = engine.feedVadChunk(floats, VAD_THRESHOLD)
                        if (vadRes.totalFrames > 0) {
                            chunkHasSpeech = vadRes.speechFrames > 0
                        }
                    }

                    if (chunkHasSpeech) {
                        speechSeen = true
                        trailingSilenceMs = 0L
                    } else if (speechSeen) {
                        trailingSilenceMs += (read * 1000L) / AudioResampler.TARGET_SAMPLE_RATE
                    }

                    onLevel(level, speechSeen, elapsedMs)

                    // Unlimited speaking time: only auto-stop when Silero VAD confirms natural pause
                    val pauseReached = vadAutoStopEnabled && speechSeen && trailingSilenceMs >= vadSilenceMs
                    if (pauseReached) {
                        if (isCapturing.compareAndSet(true, false)) {
                            runCatching { fileStream?.flush() }
                            runCatching { fileStream?.close() }
                            fileStream = null
                            runCatching { rec.stop() }
                            rec.release()
                            recorder = null

                            val result = if (sessionFile != null) {
                                handedOffToConsumer = true
                                activeTempFile = null
                                CapturedAudio(pcmFile = sessionFile, inMemoryPcm = null, sampleCount = totalSamples.get())
                            } else {
                                val arr = drainFallbackFloatAudioLocked()
                                CapturedAudio(pcmFile = null, inMemoryPcm = arr, sampleCount = arr.size.toLong())
                            }
                            onAutoStopped(result)
                            return@launch
                        }
                    }
                }
            } catch (t: Throwable) {
                captureFailed = true
                activeTempFile = null
                logger.recordError("AudioCapture", t)
                if (isCapturing.compareAndSet(true, false)) {
                    onError("Falha ao acessar o microfone.")
                }
            } finally {
                runCatching { fileStream?.flush() }
                runCatching { fileStream?.close() }
                runCatching { recorder?.stop() }
                runCatching { recorder?.release() }
                if (!handedOffToConsumer && (captureFailed || !isActive || activeTempFile == null)) {
                    runCatching { sessionFile?.delete() }
                }
            }
        }
    }

    /** Stops recording cleanly, waits up to ~64 ms for final tail frame flush, and returns audio handle. */
    suspend fun stopAndAwaitCapture(): CapturedAudio = withContext(Dispatchers.IO) {
        isCapturing.set(false)
        captureJob?.join()
        captureJob = null

        val file = activeTempFile
        activeTempFile = null
        val samples = totalSamples.get()

        if (file != null) {
            CapturedAudio(pcmFile = file, inMemoryPcm = null, sampleCount = samples)
        } else {
            val arr = drainFallbackFloatAudioLocked()
            CapturedAudio(pcmFile = null, inMemoryPcm = arr, sampleCount = arr.size.toLong())
        }
    }

    /** Aborts active capture and deletes any temporary recording file. */
    fun cancelAndDiscard() {
        isCapturing.set(false)
        captureJob?.cancel()
        captureJob = null
        runCatching { activeTempFile?.delete() }
        activeTempFile = null
        synchronized(chunkLock) {
            fallbackChunks.clear()
        }
        totalSamples.set(0L)
    }

    private fun drainFallbackFloatAudioLocked(): FloatArray {
        val parts: List<ShortArray>
        synchronized(chunkLock) {
            parts = fallbackChunks.toList()
            fallbackChunks.clear()
        }
        val count = parts.sumOf { it.size }
        if (count == 0) return FloatArray(0)
        val out = FloatArray(count)
        var offset = 0
        for (chunk in parts) {
            for (s in chunk) {
                out[offset++] = (s / 32768.0f).coerceIn(-1.0f, 1.0f)
            }
        }
        return out
    }

    companion object {
        private const val VAD_FRAME_SAMPLES = 512 // Silero 16 kHz 32 ms frame
        private const val VAD_THRESHOLD = 0.45f
        private const val STREAM_BUFFER_BYTES = 65_536
    }
}
