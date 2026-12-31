package com.edvan.falat.engine

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.annotation.VisibleForTesting
import androidx.core.content.ContextCompat
import com.edvan.falat.data.AppStrings
import com.edvan.falat.data.CrashLogger
import com.edvan.falat.data.DictationSource
import com.edvan.falat.data.DictationState
import com.edvan.falat.data.FriendlyErrorMapper
import com.edvan.falat.data.SpeechConfig
import com.edvan.falat.data.SpeechPreferences
import com.edvan.falat.data.TranscriptEntry
import com.edvan.falat.data.TranscriptHistoryRepo
import com.edvan.falat.system.ClipboardHelper
import com.edvan.falat.system.LauncherIconManager
import com.edvan.falat.ui.theme.AccentPalette
import com.edvan.falat.ui.theme.AccentPreset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Central coordinator uniting offline speech engine, unlimited capture, chunking, clipboard, and history. */
class DictationCoordinator(
    private val context: Context,
    val preferences: SpeechPreferences,
    val historyRepo: TranscriptHistoryRepo,
    val crashLogger: CrashLogger,
    val engine: SpeechEngineApi
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val captureController = AudioCaptureController(engine, crashLogger, context.cacheDir)
    private var prewarmJob: Job? = null

    private val _state = MutableStateFlow<DictationState>(DictationState.Idle)
    val state: StateFlow<DictationState> = _state.asStateFlow()

    val isModelLoaded: StateFlow<Boolean> = engine.isAsrLoadedFlow

    val config: StateFlow<SpeechConfig> = preferences.configFlow.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = SpeechConfig()
    )

    val history: StateFlow<List<TranscriptEntry>> = historyRepo.entries

    fun hasRecordAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    /** Keep cold-start footprint minimal: only preload models if their feature toggles are active. */
    fun warmupOnLaunch() {
        scope.launch {
            runCatching {
                val cfg = preferences.configFlow.first()
                if (cfg.vadAutoStopEnabled) {
                    engine.warmupVad()
                }
                if (cfg.keepModelInRam) {
                    engine.ensureAsrReady()
                }
            }.onFailure { crashLogger.recordError("Warmup", it) }
        }
    }

    /** Start or stop live microphone capture from Home button, Floating Bubble, or IME. */
    fun toggleDictation(
        source: DictationSource,
        delayMs: Int = 0,
        deliverToClipboard: Boolean = true,
        onTranscriptReady: ((String) -> Unit)? = null
    ) {
        if (captureController.capturing) {
            stopAndTranscribe(
                source = source,
                deliverToClipboard = deliverToClipboard,
                onTranscriptReady = onTranscriptReady
            )
            return
        }

        val cur = _state.value
        if (cur is DictationState.Transcribing || cur is DictationState.LoadingModel) {
            return
        }

        if (!hasRecordAudioPermission()) {
            emitFriendlyError(source, "Permission", SecurityException("RECORD_AUDIO missing"))
            return
        }

        scope.launch {
            try {
                val cfg = config.value
                val uiStr = strings()
                if (delayMs > 0) {
                    _state.value = DictationState.LoadingModel(uiStr.waitingBeforeRecording(delayMs / 1000.0))
                    delay(delayMs.toLong())
                }

                _state.value = DictationState.Listening(source = source, level = 0f, speechDetected = false, elapsedMs = 0L)

                // Performance optimization: pre-warm the ASR model in parallel while the user speaks
                prewarmJob?.cancel()
                prewarmJob = scope.launch {
                    runCatching { engine.ensureAsrReady() }
                        .onFailure {
                            Log.w(TAG, "Parallel model prewarm failure", it)
                            crashLogger.recordError("Prewarm", it)
                        }
                }

                captureController.start(
                    scope = scope,
                    vadAutoStopEnabled = cfg.vadAutoStopEnabled,
                    vadSilenceMs = cfg.vadSilenceMs,
                    onLevel = { level, speech, elapsed ->
                        _state.value = DictationState.Listening(
                            source = source,
                            level = level,
                            speechDetected = speech,
                            elapsedMs = elapsed
                        )
                    },
                    onAutoStopped = { captured ->
                        processCapturedAudio(
                            source = source,
                            captured = captured,
                            deliverToClipboard = deliverToClipboard,
                            onTranscriptReady = onTranscriptReady
                        )
                    },
                    onError = { msg ->
                        prewarmJob?.cancel()
                        prewarmJob = null
                        scope.launch {
                            if (!config.value.keepModelInRam) {
                                runCatching { engine.unloadAsrNow() }
                            }
                            emitFriendlyError(source, "AudioCapture", rawMessage = msg)
                        }
                    }
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                emitFriendlyError(source, "ToggleDictation", throwable = t)
            }
        }
    }

    fun stopAndTranscribe(
        source: DictationSource,
        deliverToClipboard: Boolean = true,
        onTranscriptReady: ((String) -> Unit)? = null
    ) {
        if (!captureController.capturing) return
        // Lock UI controls immediately into Transcrevendo state while flushing final audio frames
        _state.value = DictationState.Transcribing(source, strings().transcribing)
        scope.launch {
            try {
                val captured = captureController.stopAndAwaitCapture()
                processCapturedAudio(
                    source = source,
                    captured = captured,
                    deliverToClipboard = deliverToClipboard,
                    onTranscriptReady = onTranscriptReady
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (!config.value.keepModelInRam) {
                    runCatching { engine.unloadAsrNow() }
                }
                emitFriendlyError(source, "StopCapture", throwable = t)
            }
        }
    }

    fun cancelActive() {
        prewarmJob?.cancel()
        prewarmJob = null
        captureController.cancelAndDiscard()
        engine.abortCurrentTranscription()
        _state.value = DictationState.Idle
        if (!config.value.keepModelInRam) {
            scope.launch { engine.unloadAsrNow() }
        }
    }

    /** Decode shared audio URI offline (WhatsApp .opus/.ogg/.m4a/.mp3/.wav) and transcribe in bounded chunks. */
    fun transcribeSharedAudio(uri: Uri) {
        val cur = _state.value
        if (cur is DictationState.Transcribing || cur is DictationState.LoadingModel) return

        scope.launch {
            try {
                val uiStr = strings()
                _state.value = DictationState.LoadingModel(uiStr.statusDecodingAudio)
                val decoded = OfflineAudioDecoder.decodeUriTo16kMono(context, uri)
                decoded.fold(
                    onSuccess = { pcm ->
                        processCapturedAudio(
                            source = DictationSource.SHARED_AUDIO,
                            captured = AudioCaptureController.CapturedAudio(
                                pcmFile = null,
                                inMemoryPcm = pcm,
                                sampleCount = pcm.size.toLong()
                            ),
                            deliverToClipboard = true,
                            onTranscriptReady = null
                        )
                    },
                    onFailure = { err ->
                        emitFriendlyError(DictationSource.SHARED_AUDIO, "SharedAudioDecode", throwable = err)
                    }
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                emitFriendlyError(DictationSource.SHARED_AUDIO, "SharedAudioDecode", throwable = t)
            }
        }
    }

    /** Helper invoked during Settings / Toggle actions. */
    fun setBubbleEnabledPreference(enabled: Boolean) {
        scope.launch { preferences.setFloatingBubble(enabled) }
    }

    fun clearTransientError() {
        if (_state.value is DictationState.Failed) {
            _state.value = DictationState.Idle
        }
    }

    fun updateAppLanguage(code: String) {
        scope.launch { preferences.setAppLanguage(code) }
    }

    fun updateLanguage(code: String) {
        scope.launch { preferences.setLanguage(code) }
    }

    fun updateAccentPreset(preset: AccentPreset) {
        scope.launch {
            preferences.setAccentColor(
                mode = AccentPalette.MODE_PRESET,
                presetId = preset.id,
                argb = preset.argb
            )
            LauncherIconManager.applyPreset(context, preset)
        }
    }

    fun updateCustomAccentColor(colorArgb: Int) {
        val opaque = AccentPalette.opaque(colorArgb)
        val matchedPreset = AccentPalette.nearestPreset(opaque)
        scope.launch {
            preferences.setAccentColor(
                mode = AccentPalette.MODE_CUSTOM,
                presetId = matchedPreset.id,
                argb = opaque
            )
            LauncherIconManager.applyPreset(context, matchedPreset)
        }
    }

    fun updateStyleClean(clean: Boolean) {
        scope.launch { preferences.setStyleClean(clean) }
    }

    fun updateVadAutoStop(enabled: Boolean) {
        scope.launch { preferences.setVadAutoStop(enabled) }
    }

    fun updateVadSilenceMs(ms: Int) {
        scope.launch { preferences.setVadSilenceMs(ms) }
    }

    fun updateFixedNotification(enabled: Boolean) {
        scope.launch { preferences.setFixedNotification(enabled) }
    }

    fun updateFixedNotificationDelayMs(ms: Int) {
        scope.launch { preferences.setFixedNotificationDelayMs(ms) }
    }

    fun updateKeepModelInRam(keep: Boolean) {
        scope.launch {
            preferences.setKeepModelInRam(keep)
            if (keep && _state.value is DictationState.Idle) {
                engine.ensureAsrReady()
            } else if (!keep && _state.value !is DictationState.Transcribing && _state.value !is DictationState.Listening) {
                engine.unloadAsrNow()
            }
        }
    }

    fun updateHistoryLimit(limit: Int) {
        scope.launch {
            preferences.setHistoryLimit(limit)
            historyRepo.enforceLimit(limit)
        }
    }

    @VisibleForTesting
    internal fun setStateForTest(testState: DictationState) {
        _state.value = testState
    }

    @VisibleForTesting
    internal fun transcribeCapturedAudioForTest(
        source: DictationSource,
        captured: AudioCaptureController.CapturedAudio,
        deliverToClipboard: Boolean = false,
        onTranscriptReady: ((String) -> Unit)? = null
    ) {
        processCapturedAudio(
            source = source,
            captured = captured,
            deliverToClipboard = deliverToClipboard,
            onTranscriptReady = onTranscriptReady
        )
    }

    private fun processCapturedAudio(
        source: DictationSource,
        captured: AudioCaptureController.CapturedAudio,
        deliverToClipboard: Boolean,
        onTranscriptReady: ((String) -> Unit)?
    ) {
        if (captured.sampleCount < NativeTranscribeEngine.MIN_AUDIO_SAMPLES) {
            prewarmJob?.cancel()
            prewarmJob = null
            runCatching { captured.pcmFile?.delete() }
            scope.launch {
                if (!config.value.keepModelInRam) {
                    runCatching { engine.unloadAsrNow() }
                }
                emitFriendlyError(source, "ShortAudio", rawMessage = "audio too short")
            }
            return
        }

        scope.launch {
            val cfg = config.value
            val uiStr = strings()
            _state.value = DictationState.Transcribing(source, uiStr.transcribing)

            try {
                // Ensure any parallel speech-time prewarm settles cleanly before reading handle
                prewarmJob?.join()
                prewarmJob = null

                val segments = ArrayList<String>()
                var fatalError: Throwable? = null

                suspend fun transcribeChunk(chunk: FloatArray) {
                    if (!isActive || fatalError != null) return
                    val res = engine.transcribe(
                        pcm16k = chunk,
                        languageCode = cfg.languageCode,
                        styleClean = cfg.transcriptStyleClean,
                        keepInRam = true // Keep loaded across sequential chunks; unload in finally when !keepModelInRam
                    )
                    res.fold(
                        onSuccess = { chunkText ->
                            if (chunkText.isNotBlank()) segments.add(chunkText)
                        },
                        onFailure = { err ->
                            fatalError = err
                        }
                    )
                }

                val diskFile = captured.pcmFile
                if (diskFile != null) {
                    AudioChunker.streamPcm16FileChunks(diskFile) { chunk, _ ->
                        transcribeChunk(chunk)
                    }
                } else {
                    val pcm = captured.inMemoryPcm ?: FloatArray(0)
                    for (range in AudioChunker.splitFloatRanges(pcm)) {
                        val slice = pcm.copyOfRange(range.first, range.last + 1)
                        transcribeChunk(slice)
                    }
                }

                if (!config.value.keepModelInRam) {
                    engine.unloadAsrNow()
                }

                val err = fatalError
                if (err != null && segments.isEmpty()) {
                    emitFriendlyError(source, "Transcribe", throwable = err)
                    return@launch
                }

                val finalText = AudioChunker.joinTranscriptSegments(segments)
                if (finalText.isBlank()) {
                    emitFriendlyError(source, "TranscribeEmpty", rawMessage = "no speech detected")
                    return@launch
                }

                if (cfg.historyLimit > 0) {
                    historyRepo.add(
                        text = finalText,
                        languageCode = cfg.languageCode,
                        source = source,
                        maxEntries = cfg.historyLimit
                    )
                }

                onTranscriptReady?.invoke(finalText)

                val copied = if (deliverToClipboard) {
                    ClipboardHelper.copyToClipboard(context, finalText)
                } else {
                    false
                }

                _state.value = DictationState.Completed(
                    source = source,
                    text = finalText,
                    copiedToClipboard = copied
                )
            } catch (ce: CancellationException) {
                _state.value = DictationState.Idle
                throw ce
            } catch (t: Throwable) {
                emitFriendlyError(source, "Transcribe", throwable = t)
            } finally {
                runCatching { captured.pcmFile?.delete() }
                if (!config.value.keepModelInRam) {
                    runCatching { engine.unloadAsrNow() }
                }
            }
        }
    }

    private fun emitFriendlyError(
        source: DictationSource,
        tag: String,
        throwable: Throwable? = null,
        rawMessage: String? = null
    ) {
        val technical = rawMessage ?: throwable?.message ?: tag
        Log.w(TAG, "[$tag] $technical", throwable)
        if (throwable != null && throwable !is CancellationException) {
            crashLogger.recordError(tag, throwable)
        } else if (rawMessage != null) {
            crashLogger.recordInfo(tag, rawMessage)
        }
        val mapped = FriendlyErrorMapper.map(
            throwable = throwable,
            rawMessage = rawMessage,
            strings = strings()
        )
        _state.value = if (mapped.isCancellation) {
            DictationState.Idle
        } else {
            DictationState.Failed(source, mapped.userMessage)
        }
    }

    private fun strings(): AppStrings = AppStrings.forContext(context, config.value.appLanguage)

    companion object {
        private const val TAG = "FalaTCoordinator"
    }
}
