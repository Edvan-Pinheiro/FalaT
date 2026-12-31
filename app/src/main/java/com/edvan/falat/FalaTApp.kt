package com.edvan.falat

import android.app.Application
import android.content.ComponentCallbacks2
import com.edvan.falat.data.CrashLogger
import com.edvan.falat.data.DictationState
import com.edvan.falat.data.SpeechPreferences
import com.edvan.falat.data.TranscriptHistoryRepo
import com.edvan.falat.engine.DictationCoordinator
import com.edvan.falat.engine.NativeTranscribeEngine
import java.io.File

/** Application container initializing pure offline preferences, crash logger, history, and JNI engine. */
class FalaTApp : Application() {

    lateinit var crashLogger: CrashLogger
        private set

    lateinit var preferences: SpeechPreferences
        private set

    lateinit var historyRepo: TranscriptHistoryRepo
        private set

    lateinit var engine: NativeTranscribeEngine
        private set

    lateinit var coordinator: DictationCoordinator
        private set

    override fun onCreate() {
        super.onCreate()
        crashLogger = CrashLogger(File(noBackupFilesDir, "crash_log.txt")).apply {
            installUncaughtHandler()
        }
        preferences = SpeechPreferences(this)
        historyRepo = TranscriptHistoryRepo(File(filesDir, "transcript_history.json"))
        engine = NativeTranscribeEngine(this, crashLogger)
        coordinator = DictationCoordinator(
            context = this,
            preferences = preferences,
            historyRepo = historyRepo,
            crashLogger = crashLogger,
            engine = engine
        )
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (!::coordinator.isInitialized || !::engine.isInitialized) return
        val cur = coordinator.state.value
        val activeWork = cur is DictationState.Listening ||
            cur is DictationState.Transcribing ||
            cur is DictationState.LoadingModel
        if (activeWork) return

        @Suppress("DEPRECATION")
        val shouldTrim = level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW
        if (shouldTrim) {
            // Non-blocking tryLock inside engine guarantees ongoing work is never disrupted
            engine.trimIdleMemory()
        }
    }
}
