package com.edvan.falat.engine

import android.content.Context
import com.edvan.falat.data.CrashLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/** Abstraction enabling pure JVM / Robolectric testing without loading Android ELF libraries. */
interface SpeechEngineApi {
    val isAsrLoadedFlow: StateFlow<Boolean>
    val isAsrLoaded: Boolean
        get() = isAsrLoadedFlow.value

    suspend fun warmupVad(): Boolean
    suspend fun ensureAsrReady(): Boolean
    fun resetVadStream()
    fun feedVadChunk(pcm16k: FloatArray, threshold: Float = 0.5f): VadChunkResult
    suspend fun transcribe(pcm16k: FloatArray, languageCode: String?, styleClean: Boolean, keepInRam: Boolean): Result<String>
    fun abortCurrentTranscription()
    fun unloadAsr()
    suspend fun unloadAsrNow() = unloadAsr()
    fun trimIdleMemory(): Boolean = false
}

data class VadChunkResult(val totalFrames: Int, val speechFrames: Int)

/** Thread-safe JNI wrapper around Cohere Transcribe 2.0 Nano Q8_0 and Silero VAD v6.2. */
class NativeTranscribeEngine(
    private val context: Context,
    private val logger: CrashLogger
) : SpeechEngineApi {

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val assetManager = AssetModelManager(context.applicationContext, logger)
    private val asrMutex = Mutex()
    private val vadLock = Any()
    private val asrHandle = AtomicLong(0L)
    private val vadHandle = AtomicLong(0L)
    private val discardPendingPrewarm = AtomicBoolean(false)

    private val _isAsrLoadedFlow = MutableStateFlow(false)
    override val isAsrLoadedFlow: StateFlow<Boolean> = _isAsrLoadedFlow.asStateFlow()

    private val optimalThreads: Int by lazy { CpuTopology.detectOptimalThreads() }

    override suspend fun warmupVad(): Boolean = withContext(Dispatchers.IO) {
        ensureLibraryLoaded()
        synchronized(vadLock) {
            if (vadHandle.get() != 0L) return@withContext true
            val ptr = assetManager.loadModel(
                assetName = AssetModelManager.SILERO_VAD_ASSET,
                loadViaFd = { fd, off, len -> nativeLoadVadFd(fd, off, len) },
                loadViaFile = { path -> nativeLoadVadFile(path) }
            )
            if (ptr == 0L) {
                logger.recordInfo("Engine", "VAD load failed: ${nativeGetLastError()}")
                return@withContext false
            }
            vadHandle.set(ptr)
            true
        }
    }

    override suspend fun ensureAsrReady(): Boolean {
        discardPendingPrewarm.set(false)
        return asrMutex.withLock {
            withContext(Dispatchers.IO) {
                if (discardPendingPrewarm.get()) {
                    unloadAsrLocked()
                    return@withContext false
                }
                val loaded = ensureAsrLoadedLocked() != 0L
                if (loaded && discardPendingPrewarm.get()) {
                    unloadAsrLocked()
                    return@withContext false
                }
                loaded
            }
        }
    }

    override fun resetVadStream() {
        val ptr = vadHandle.get()
        if (ptr != 0L) {
            synchronized(vadLock) {
                if (vadHandle.get() == ptr) {
                    nativeVadReset(ptr)
                }
            }
        }
    }

    override fun feedVadChunk(pcm16k: FloatArray, threshold: Float): VadChunkResult {
        val ptr = vadHandle.get()
        if (ptr == 0L || pcm16k.isEmpty()) return VadChunkResult(0, 0)
        val packed = synchronized(vadLock) {
            if (vadHandle.get() != ptr) return VadChunkResult(0, 0)
            nativeVadFeedChunk(ptr, pcm16k, threshold)
        }
        if (packed < 0L) return VadChunkResult(0, 0)
        val total = ((packed ushr 32) and 0xFFFFFFFFL).toInt()
        val speech = (packed and 0xFFFFFFFFL).toInt()
        return VadChunkResult(totalFrames = total, speechFrames = speech)
    }

    override suspend fun transcribe(
        pcm16k: FloatArray,
        languageCode: String?,
        styleClean: Boolean,
        keepInRam: Boolean
    ): Result<String> {
        discardPendingPrewarm.set(false)
        return asrMutex.withLock {
            withContext(Dispatchers.IO) {
                if (pcm16k.size < MIN_AUDIO_SAMPLES) {
                    if (!keepInRam) {
                        unloadAsrLocked()
                    }
                    return@withContext Result.failure(IllegalStateException("Áudio muito curto para transcrever."))
                }
                val ptr = ensureAsrLoadedLocked()
                if (ptr == 0L) {
                    val err = nativeGetLastError().ifBlank { "Falha ao carregar modelo offline." }
                    return@withContext Result.failure(IllegalStateException(err))
                }

                return@withContext try {
                    val langArg = languageCode?.takeIf { it.isNotBlank() && it != "auto" }
                    val text = nativeTranscribe(ptr, pcm16k, langArg, styleClean)
                    if (text == null) {
                        val err = nativeGetLastError().ifBlank { "Não foi possível concluir a transcrição." }
                        Result.failure(IllegalStateException(err))
                    } else {
                        Result.success(text.trim())
                    }
                } finally {
                    if (!keepInRam) {
                        unloadAsrLocked()
                    }
                }
            }
        }
    }

    override fun abortCurrentTranscription() {
        discardPendingPrewarm.set(true)
        val ptr = asrHandle.get()
        if (ptr != 0L) {
            nativeAbortAsr(ptr)
        }
    }

    override fun unloadAsr() {
        discardPendingPrewarm.set(true)
        engineScope.launch {
            asrMutex.withLock {
                unloadAsrLocked()
            }
        }
    }

    override suspend fun unloadAsrNow() {
        discardPendingPrewarm.set(true)
        asrMutex.withLock {
            withContext(Dispatchers.IO) {
                unloadAsrLocked()
            }
        }
    }

    override fun trimIdleMemory(): Boolean {
        if (asrHandle.get() == 0L) return false
        if (!asrMutex.tryLock()) {
            // Respect ongoing inference or model prewarm; never interrupt active work
            return false
        }
        engineScope.launch {
            try {
                unloadAsrLocked()
            } finally {
                asrMutex.unlock()
            }
        }
        return true
    }

    private fun ensureAsrLoadedLocked(): Long {
        val existing = asrHandle.get()
        if (existing != 0L) {
            _isAsrLoadedFlow.value = true
            return existing
        }
        ensureLibraryLoaded()
        val ptr = assetManager.loadModel(
            assetName = AssetModelManager.COHERE_MODEL_ASSET,
            loadViaFd = { fd, off, len -> nativeLoadAsrFd(fd, off, len, optimalThreads) },
            loadViaFile = { path -> nativeLoadAsrFile(path, optimalThreads) }
        )
        if (ptr != 0L) {
            asrHandle.set(ptr)
            _isAsrLoadedFlow.value = true
        }
        return ptr
    }

    private fun unloadAsrLocked() {
        val current = asrHandle.getAndSet(0L)
        if (current != 0L) {
            nativeUnloadAsr(current)
        }
        _isAsrLoadedFlow.value = false
    }

    companion object {
        const val MIN_AUDIO_SAMPLES = 1600 // 100 ms at 16 kHz

        @Volatile
        private var libLoaded = false

        private fun ensureLibraryLoaded() {
            if (!libLoaded) {
                synchronized(NativeTranscribeEngine::class.java) {
                    if (!libLoaded) {
                        System.loadLibrary("falat_jni")
                        libLoaded = true
                    }
                }
            }
        }

        @JvmStatic
        external fun nativeGetLastError(): String

        @JvmStatic
        external fun nativeLoadAsrFd(fd: Int, offset: Long, length: Long, nThreads: Int): Long

        @JvmStatic
        external fun nativeLoadAsrFile(path: String, nThreads: Int): Long

        @JvmStatic
        external fun nativeUnloadAsr(handle: Long)

        @JvmStatic
        external fun nativeAbortAsr(handle: Long)

        @JvmStatic
        external fun nativeTranscribe(handle: Long, pcm: FloatArray, language: String?, styleClean: Boolean): String?

        @JvmStatic
        external fun nativeLoadVadFd(fd: Int, offset: Long, length: Long): Long

        @JvmStatic
        external fun nativeLoadVadFile(path: String): Long

        @JvmStatic
        external fun nativeUnloadVad(handle: Long)

        @JvmStatic
        external fun nativeVadReset(handle: Long)

        @JvmStatic
        external fun nativeVadFeedChunk(handle: Long, pcm: FloatArray, threshold: Float): Long
    }
}
