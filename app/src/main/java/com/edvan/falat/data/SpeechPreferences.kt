package com.edvan.falat.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.edvan.falat.ui.theme.AccentPalette
import com.edvan.falat.ui.theme.AccentPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.speechDataStore: DataStore<Preferences> by preferencesDataStore(name = "falat_prefs")

/** Local DataStore repository for user dictation settings. */
class SpeechPreferences(private val context: Context) {

    private object Keys {
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val LANGUAGE = stringPreferencesKey("language_code")
        val ACCENT_MODE = stringPreferencesKey("accent_mode")
        val ACCENT_PRESET_ID = stringPreferencesKey("accent_preset_id")
        val ACCENT_COLOR_ARGB = intPreferencesKey("accent_color_argb")
        val STYLE_CLEAN = booleanPreferencesKey("style_clean")
        val VAD_AUTO_STOP = booleanPreferencesKey("vad_auto_stop")
        val VAD_SILENCE_MS = intPreferencesKey("vad_silence_ms")
        val FLOATING_BUBBLE = booleanPreferencesKey("floating_bubble")
        val FIXED_NOTIF = booleanPreferencesKey("fixed_notif")
        val FIXED_NOTIF_DELAY_MS = intPreferencesKey("fixed_notif_delay_ms")
        val KEEP_MODEL_RAM = booleanPreferencesKey("keep_model_ram")
        val SAVE_HISTORY = booleanPreferencesKey("save_history")
        val HISTORY_LIMIT = intPreferencesKey("history_limit")
    }

    val configFlow: Flow<SpeechConfig> = context.speechDataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs ->
            val migratedLimit = prefs[Keys.HISTORY_LIMIT]
                ?: if (prefs[Keys.SAVE_HISTORY] == false) 0 else 5
            val rawPreset = AccentPreset.fromId(prefs[Keys.ACCENT_PRESET_ID])
            val rawMode = prefs[Keys.ACCENT_MODE] ?: AccentPalette.MODE_PRESET
            val safeMode = if (rawMode == AccentPalette.MODE_CUSTOM) {
                AccentPalette.MODE_CUSTOM
            } else {
                AccentPalette.MODE_PRESET
            }
            val rawColor = prefs[Keys.ACCENT_COLOR_ARGB]?.let { AccentPalette.opaque(it) }
                ?: rawPreset.argb
            SpeechConfig(
                appLanguage = prefs[Keys.APP_LANGUAGE] ?: AppLanguage.SYSTEM.code,
                languageCode = prefs[Keys.LANGUAGE] ?: SupportedLanguage.PORTUGUESE.code,
                accentMode = safeMode,
                accentPresetId = rawPreset.id,
                accentColorArgb = if (safeMode == AccentPalette.MODE_PRESET) rawPreset.argb else rawColor,
                transcriptStyleClean = prefs[Keys.STYLE_CLEAN] ?: true,
                vadAutoStopEnabled = prefs[Keys.VAD_AUTO_STOP] ?: false,
                vadSilenceMs = (prefs[Keys.VAD_SILENCE_MS] ?: 1200).coerceIn(700, 3000),
                floatingBubbleEnabled = prefs[Keys.FLOATING_BUBBLE] ?: false,
                fixedNotificationEnabled = prefs[Keys.FIXED_NOTIF] ?: false,
                fixedNotificationDelayMs = (prefs[Keys.FIXED_NOTIF_DELAY_MS] ?: 0).coerceIn(0, 2000),
                keepModelInRam = prefs[Keys.KEEP_MODEL_RAM] ?: false,
                historyLimit = migratedLimit.coerceIn(0, 200)
            )
        }

    suspend fun setAppLanguage(code: String) = update { it[Keys.APP_LANGUAGE] = code }
    suspend fun setLanguage(code: String) = update { it[Keys.LANGUAGE] = code }
    suspend fun setAccentColor(mode: String, presetId: String, argb: Int) {
        val safeMode = if (mode == AccentPalette.MODE_CUSTOM) {
            AccentPalette.MODE_CUSTOM
        } else {
            AccentPalette.MODE_PRESET
        }
        val safePreset = AccentPreset.fromId(presetId)
        val safeArgb = if (safeMode == AccentPalette.MODE_PRESET) {
            safePreset.argb
        } else {
            AccentPalette.opaque(argb)
        }
        update {
            it[Keys.ACCENT_MODE] = safeMode
            it[Keys.ACCENT_PRESET_ID] = safePreset.id
            it[Keys.ACCENT_COLOR_ARGB] = safeArgb
        }
    }
    suspend fun setStyleClean(clean: Boolean) = update { it[Keys.STYLE_CLEAN] = clean }
    suspend fun setVadAutoStop(enabled: Boolean) = update { it[Keys.VAD_AUTO_STOP] = enabled }
    suspend fun setVadSilenceMs(ms: Int) = update { it[Keys.VAD_SILENCE_MS] = ms.coerceIn(700, 3000) }
    suspend fun setFloatingBubble(enabled: Boolean) = update { it[Keys.FLOATING_BUBBLE] = enabled }
    suspend fun setFixedNotification(enabled: Boolean) = update { it[Keys.FIXED_NOTIF] = enabled }
    suspend fun setFixedNotificationDelayMs(ms: Int) = update { it[Keys.FIXED_NOTIF_DELAY_MS] = ms.coerceIn(0, 2000) }
    suspend fun setKeepModelInRam(keep: Boolean) = update { it[Keys.KEEP_MODEL_RAM] = keep }
    suspend fun setHistoryLimit(limit: Int) {
        val safe = limit.coerceIn(0, 200)
        update {
            it[Keys.HISTORY_LIMIT] = safe
            it[Keys.SAVE_HISTORY] = safe > 0
        }
    }

    private suspend fun update(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.speechDataStore.edit(block)
    }
}
