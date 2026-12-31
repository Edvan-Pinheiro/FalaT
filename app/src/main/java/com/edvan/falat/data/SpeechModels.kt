package com.edvan.falat.data

import com.edvan.falat.ui.theme.AccentPalette
import com.edvan.falat.ui.theme.AccentPreset

/** Supported offline speech recognition language options verified in Cohere Transcribe 2.0 Nano. */
enum class SupportedLanguage(val code: String, val label: String, val shortTag: String) {
    AUTO("auto", "Automático (Detectar)", "AUTO"),
    PORTUGUESE("pt", "Português (Brasil)", "PT-BR"),
    ENGLISH("en", "Inglês", "EN"),
    SPANISH("es", "Espanhol", "ES"),
    FRENCH("fr", "Francês", "FR"),
    GERMAN("de", "Alemão", "DE"),
    GREEK("el", "Grego", "EL"),
    ITALIAN("it", "Italiano", "IT"),
    DUTCH("nl", "Holandês", "NL"),
    POLISH("pl", "Polonês", "PL"),
    CHINESE("zh", "Chinês", "ZH"),
    JAPANESE("ja", "Japonês", "JA"),
    KOREAN("ko", "Coreano", "KO"),
    VIETNAMESE("vi", "Vietnamita", "VI"),
    ARABIC("ar", "Árabe", "AR");

    companion object {
        fun fromCode(code: String?): SupportedLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: PORTUGUESE
    }

    fun displayName(uiLocale: ResolvedUiLocale): String = when (uiLocale) {
        ResolvedUiLocale.PT_BR -> label
        ResolvedUiLocale.EN -> when (this) {
            AUTO -> "Automatic (Detect)"
            PORTUGUESE -> "Portuguese (Brazil)"
            ENGLISH -> "English"
            SPANISH -> "Spanish"
            FRENCH -> "French"
            GERMAN -> "German"
            GREEK -> "Greek"
            ITALIAN -> "Italian"
            DUTCH -> "Dutch"
            POLISH -> "Polish"
            CHINESE -> "Chinese"
            JAPANESE -> "Japanese"
            KOREAN -> "Korean"
            VIETNAMESE -> "Vietnamese"
            ARABIC -> "Arabic"
        }
        ResolvedUiLocale.ES -> when (this) {
            AUTO -> "Automático (Detectar)"
            PORTUGUESE -> "Portugués (Brasil)"
            ENGLISH -> "Inglés"
            SPANISH -> "Español"
            FRENCH -> "Francés"
            GERMAN -> "Alemán"
            GREEK -> "Griego"
            ITALIAN -> "Italiano"
            DUTCH -> "Neerlandés"
            POLISH -> "Polaco"
            CHINESE -> "Chino"
            JAPANESE -> "Japonés"
            KOREAN -> "Coreano"
            VIETNAMESE -> "Vietnamita"
            ARABIC -> "Árabe"
        }
    }
}

/** Where a dictation or audio transcription originated. */
enum class DictationSource(val label: String) {
    MICROPHONE("Microfone"),
    FLOATING_BUBBLE("Bolha"),
    VOICE_KEYBOARD("Teclado"),
    SHARED_AUDIO("Áudio")
}

/** Persistent user preferences stored purely on device. */
data class SpeechConfig(
    val appLanguage: String = AppLanguage.SYSTEM.code,
    val languageCode: String = SupportedLanguage.PORTUGUESE.code,
    val accentMode: String = AccentPalette.MODE_PRESET,
    val accentPresetId: String = AccentPreset.ROSE.id,
    val accentColorArgb: Int = AccentPreset.ROSE.argb,
    val transcriptStyleClean: Boolean = true,
    val vadAutoStopEnabled: Boolean = false,
    val vadSilenceMs: Int = 1200,
    val floatingBubbleEnabled: Boolean = false,
    val fixedNotificationEnabled: Boolean = false,
    val fixedNotificationDelayMs: Int = 0,
    val keepModelInRam: Boolean = false,
    val historyLimit: Int = 5
) {
    val saveHistory: Boolean
        get() = historyLimit > 0

    companion object {
        val HISTORY_LIMIT_OPTIONS = listOf(0, 5, 10, 25, 50)
    }
}

/** Local history record kept on disk only when saveHistory is enabled. */
data class TranscriptEntry(
    val id: String,
    val text: String,
    val timestampMs: Long,
    val languageCode: String,
    val source: DictationSource
)

/** Observable dictation engine phase shared across UI, Bubble, and IME. */
sealed interface DictationState {
    data object Idle : DictationState
    data class LoadingModel(val statusMessage: String = "Preparando motor offline...") : DictationState
    data class Listening(
        val source: DictationSource,
        val level: Float = 0f,
        val speechDetected: Boolean = false,
        val elapsedMs: Long = 0L
    ) : DictationState

    data class Transcribing(
        val source: DictationSource,
        val statusMessage: String = "Transcrevendo..."
    ) : DictationState

    data class Completed(
        val source: DictationSource,
        val text: String,
        val copiedToClipboard: Boolean = false
    ) : DictationState

    data class Failed(
        val source: DictationSource,
        val reason: String
    ) : DictationState
}
