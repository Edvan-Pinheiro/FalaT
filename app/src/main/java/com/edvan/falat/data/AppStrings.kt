package com.edvan.falat.data

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import androidx.core.os.ConfigurationCompat
import java.util.Locale

/** Selectable UI language modes persisted independently from speech recognition language. */
enum class AppLanguage(val code: String, val nativeLabel: String, val shortTag: String) {
    SYSTEM("system", "Automático (Sistema)", "AUTO"),
    PORTUGUESE("pt", "Português (Brasil)", "PT-BR"),
    ENGLISH("en", "English", "EN"),
    SPANISH("es", "Español", "ES");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM
    }
}

/** Concrete UI locale resolved from [AppLanguage] and device OS configuration. */
enum class ResolvedUiLocale(val langTag: String) {
    PT_BR("pt"),
    EN("en"),
    ES("es")
}

/** Concise, native-reviewed UI strings across Compose screens, IME, Bubble, and Notification. */
data class AppStrings(
    val locale: ResolvedUiLocale,
    val navHome: String,
    val navHistory: String,
    val navSettings: String,
    val copiedShort: String,
    val textCopied: String,
    val historyCleared: String,
    val bubbleHidden: String,
    val bubbleEnabledMsg: String,
    val overlayPermissionPrompt: String,
    val shareChooserTitle: String,
    // Home
    val offlineOnDevice: String,
    val offlineBadge: String,
    val floatingBubble: String,
    val activeOnScreen: String,
    val grantOverlay: String,
    val shortcutOverApps: String,
    val autoStopBadge: String,
    val manualBadge: String,
    val tapToDictate: String,
    val preparing: String,
    val transcribing: String,
    val dismiss: String,
    val importAudio: String,
    val speechLanguageTitle: String,
    val close: String,
    val actionStop: String,
    val actionDictate: String,
    // History
    val localOnly: String,
    val savingDisabled: String,
    val clear: String,
    val historyEmpty: String,
    val nothingSaved: String,
    val clearHistoryDialogTitle: String,
    val clearHistoryDialogBody: String,
    val delete: String,
    val cancel: String,
    val copyDesc: String,
    val shareDesc: String,
    val deleteDesc: String,
    // Settings
    val settingsTitle: String,
    val accentColorTitle: String,
    val accentPresetRose: String,
    val accentPresetBlue: String,
    val accentPresetGreen: String,
    val accentPresetOrange: String,
    val accentPresetLavender: String,
    val accentPresetGray: String,
    val accentCustomOptionLabel: String,
    val accentCustomPickerTitle: String,
    val accentHueLabel: String,
    val accentShadeLabel: String,
    val accentApplyLabel: String,
    val sectionSpeechEngine: String,
    val appLanguageTitle: String,
    val systemOptionLabel: String,
    val autoPunctuation: String,
    val stopOnSilence: String,
    val pauseLabelPrefix: String,
    val keepInRam: String,
    val modelInRam: String,
    val modelUnloaded: String,
    val sectionShortcuts: String,
    val overlayAuthorized: String,
    val permissionPending: String,
    val voiceKeyboard: String,
    val enabled: String,
    val disabled: String,
    val activate: String,
    val select: String,
    val fixedNotification: String,
    val delayLabelPrefix: String,
    val sectionPrivacyHistory: String,
    val offlineNoInternet: String,
    val historyLimitTitle: String,
    val historyDisabledLabel: String,
    val historyUpToPrefix: String,
    val clearHistoryButton: String,
    // IME
    val imeKeyboardSwitch: String,
    val imeTapToSpeakHint: String,
    val imeTapToSpeakCta: String,
    val imeStopTranscribeCta: String,
    val imeListening: String,
    val imeTextInserted: String,
    val imeDeleteDesc: String,
    val imeEnterDesc: String,
    val imeRamUsageDesc: String,
    // Bubble & Notification
    val notifTitle: String,
    val notifQuickReady: String,
    val notifTapOneTap: String,
    val notifTapDictate: String,
    val notifBubbleActive: String,
    val notifBubbleReady: String,
    val notifMicReady: String,
    val notifActionDictate: String,
    val notifActionClose: String,
    val bubbleGrantMic: String,
    val bubbleCopiedPrefix: String,
    // Coordinator / Capture / Decoder friendly messages
    val errMicUnavailableShort: String,
    val errMicPermissionRequired: String,
    val errAudioNotUnderstood: String,
    val errAudioTooShort: String,
    val errInsufficientMemory: String,
    val errGenericCouldNotTranscribe: String,
    val errMicFailed: String,
    val errModelLoadFailed: String,
    val errDecodeGeneric: String,
    val errDecodeUnsupported: String,
    val errDecodePermission: String,
    val statusDecodingAudio: String,
    val statusPreparingEngine: String
) {
    fun listeningWithTimer(timeText: String): String = when (locale) {
        ResolvedUiLocale.PT_BR -> "Ouvindo ($timeText)"
        ResolvedUiLocale.EN -> "Listening ($timeText)"
        ResolvedUiLocale.ES -> "Escuchando ($timeText)"
    }

    fun waitingBeforeRecording(seconds: Double): String = when (locale) {
        ResolvedUiLocale.PT_BR -> "Aguardando ${seconds}s antes de gravar..."
        ResolvedUiLocale.EN -> "Waiting ${seconds}s before recording..."
        ResolvedUiLocale.ES -> "Esperando ${seconds}s antes de grabar..."
    }

    fun sourceLabel(source: DictationSource): String = when (locale) {
        ResolvedUiLocale.PT_BR -> when (source) {
            DictationSource.MICROPHONE -> "Microfone"
            DictationSource.FLOATING_BUBBLE -> "Bolha"
            DictationSource.VOICE_KEYBOARD -> "Teclado"
            DictationSource.SHARED_AUDIO -> "Áudio"
        }
        ResolvedUiLocale.EN -> when (source) {
            DictationSource.MICROPHONE -> "Mic"
            DictationSource.FLOATING_BUBBLE -> "Bubble"
            DictationSource.VOICE_KEYBOARD -> "Keyboard"
            DictationSource.SHARED_AUDIO -> "Audio"
        }
        ResolvedUiLocale.ES -> when (source) {
            DictationSource.MICROPHONE -> "Micrófono"
            DictationSource.FLOATING_BUBBLE -> "Burbuja"
            DictationSource.VOICE_KEYBOARD -> "Teclado"
            DictationSource.SHARED_AUDIO -> "Audio"
        }
    }

    fun appLanguageDisplayName(lang: AppLanguage): String = when (lang) {
        AppLanguage.SYSTEM -> systemOptionLabel
        else -> lang.nativeLabel
    }

    companion object {
        fun resolveLocale(appLanguageCode: String?, systemLocale: Locale = Locale.getDefault()): ResolvedUiLocale {
            return when (AppLanguage.fromCode(appLanguageCode)) {
                AppLanguage.PORTUGUESE -> ResolvedUiLocale.PT_BR
                AppLanguage.ENGLISH -> ResolvedUiLocale.EN
                AppLanguage.SPANISH -> ResolvedUiLocale.ES
                AppLanguage.SYSTEM -> when (systemLocale.language.lowercase(Locale.ROOT)) {
                    "pt" -> ResolvedUiLocale.PT_BR
                    "es" -> ResolvedUiLocale.ES
                    else -> ResolvedUiLocale.EN
                }
            }
        }

        fun systemLocaleOf(context: Context): Locale {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val perAppLocale = runCatching {
                    val locales = context.getSystemService(LocaleManager::class.java)?.applicationLocales
                    if (locales != null && !locales.isEmpty) locales[0] else null
                }.getOrNull()
                if (perAppLocale != null) return perAppLocale
            }
            val directLocale = ConfigurationCompat.getLocales(context.resources.configuration)[0]
            if (directLocale != null) return directLocale
            val baseCtx = context.applicationContext
            if (baseCtx != null && baseCtx !== context) {
                ConfigurationCompat.getLocales(baseCtx.resources.configuration)[0]?.let { return it }
            }
            return Locale.getDefault()
        }

        fun forContext(context: Context, appLanguageCode: String?): AppStrings =
            forLocale(resolveLocale(appLanguageCode, systemLocaleOf(context)))

        fun forLocale(locale: ResolvedUiLocale): AppStrings = when (locale) {
            ResolvedUiLocale.PT_BR -> PT_BR
            ResolvedUiLocale.EN -> EN
            ResolvedUiLocale.ES -> ES
        }

        private val PT_BR = AppStrings(
            locale = ResolvedUiLocale.PT_BR,
            navHome = "Início",
            navHistory = "Histórico",
            navSettings = "Ajustes",
            copiedShort = "Copiado",
            textCopied = "Texto copiado.",
            historyCleared = "Histórico apagado.",
            bubbleHidden = "Bolha Flutuante ocultada.",
            bubbleEnabledMsg = "Bolha Flutuante ativada! Arraste para qualquer borda.",
            overlayPermissionPrompt = "Autorize 'Permitir sobreposição a outros apps' e volte ao FalaT.",
            shareChooserTitle = "Compartilhar transcrição",
            offlineOnDevice = "Offline no aparelho",
            offlineBadge = "100% Offline",
            floatingBubble = "Bolha Flutuante",
            activeOnScreen = "Ativa na tela",
            grantOverlay = "Liberar sobreposição",
            shortcutOverApps = "Atalho sobre apps",
            autoStopBadge = "Pausa auto",
            manualBadge = "Manual",
            tapToDictate = "Toque para ditar",
            preparing = "Preparando...",
            transcribing = "Transcrevendo...",
            dismiss = "Dispensar",
            importAudio = "Importar áudio",
            speechLanguageTitle = "Idioma da fala",
            close = "Fechar",
            actionStop = "Parar",
            actionDictate = "Ditar",
            localOnly = "Apenas local",
            savingDisabled = "Salvamento desativado",
            clear = "Limpar",
            historyEmpty = "Histórico vazio",
            nothingSaved = "Nada salvo ainda",
            clearHistoryDialogTitle = "Limpar histórico?",
            clearHistoryDialogBody = "Apagar todos os itens salvos?",
            delete = "Apagar",
            cancel = "Cancelar",
            copyDesc = "Copiar",
            shareDesc = "Compartilhar",
            deleteDesc = "Excluir",
            settingsTitle = "Ajustes",
            accentColorTitle = "Accent Color",
            accentPresetRose = "Rosa Oficial FalaT",
            accentPresetBlue = "Azul Suave",
            accentPresetGreen = "Verde Suave",
            accentPresetOrange = "Laranja Suave",
            accentPresetLavender = "Lavanda Suave",
            accentPresetGray = "Cinza Neutro",
            accentCustomOptionLabel = "Cor personalizada",
            accentCustomPickerTitle = "Escolher cor personalizada",
            accentHueLabel = "Matiz",
            accentShadeLabel = "Brilho e saturação",
            accentApplyLabel = "Aplicar",
            sectionSpeechEngine = "Fala e Motor",
            appLanguageTitle = "Idioma do aplicativo",
            systemOptionLabel = "Automático (Sistema)",
            autoPunctuation = "Pontuação automática",
            stopOnSilence = "Parar ao silenciar",
            pauseLabelPrefix = "Pausa",
            keepInRam = "Manter na RAM",
            modelInRam = "Modelo na RAM",
            modelUnloaded = "Descarregado",
            sectionShortcuts = "Atalhos",
            overlayAuthorized = "Autorizada",
            permissionPending = "Permissão pendente",
            voiceKeyboard = "Teclado de Voz",
            enabled = "Ativado",
            disabled = "Desativado",
            activate = "Ativar",
            select = "Selecionar",
            fixedNotification = "Notificação Fixa",
            delayLabelPrefix = "Atraso",
            sectionPrivacyHistory = "Privacidade e Histórico",
            offlineNoInternet = "100% Offline (sem internet)",
            historyLimitTitle = "Limite do histórico",
            historyDisabledLabel = "Não salva",
            historyUpToPrefix = "Até",
            clearHistoryButton = "Apagar Histórico",
            imeKeyboardSwitch = "Teclado",
            imeTapToSpeakHint = "Toque para falar",
            imeTapToSpeakCta = "Tocar para Falar",
            imeStopTranscribeCta = "Parar e Transcrever",
            imeListening = "Ouvindo...",
            imeTextInserted = "Texto inserido",
            imeDeleteDesc = "Apagar",
            imeEnterDesc = "Enviar",
            imeRamUsageDesc = "Uso de RAM",
            notifTitle = "FalaT Offline",
            notifQuickReady = "Notificação rápida pronta",
            notifTapOneTap = "Toque para ditar com 1 toque",
            notifTapDictate = "Toque para ditar",
            notifBubbleActive = "Bolha Flutuante ativa",
            notifBubbleReady = "Bolha Flutuante pronta",
            notifMicReady = "Microfone pronto para ditado offline",
            notifActionDictate = "Ditar",
            notifActionClose = "Fechar",
            bubbleGrantMic = "Permissão do microfone necessária",
            bubbleCopiedPrefix = "Copiado: ",
            errMicUnavailableShort = "Microfone indisponível",
            errMicPermissionRequired = "Permissão do microfone necessária",
            errAudioNotUnderstood = "Áudio não compreendido",
            errAudioTooShort = "Áudio muito curto",
            errInsufficientMemory = "Memória insuficiente",
            errGenericCouldNotTranscribe = "Não foi possível transcrever",
            errMicFailed = "Falha ao acessar o microfone.",
            errModelLoadFailed = "Falha ao carregar modelo offline.",
            errDecodeGeneric = "Não foi possível decodificar este arquivo de áudio.",
            errDecodeUnsupported = "Formato de áudio não suportado neste aparelho.",
            errDecodePermission = "Sem permissão para ler este arquivo de áudio.",
            statusDecodingAudio = "Decodificando áudio offline...",
            statusPreparingEngine = "Preparando motor offline..."
        )

        private val EN = AppStrings(
            locale = ResolvedUiLocale.EN,
            navHome = "Home",
            navHistory = "History",
            navSettings = "Settings",
            copiedShort = "Copied",
            textCopied = "Text copied.",
            historyCleared = "History cleared.",
            bubbleHidden = "Floating Bubble hidden.",
            bubbleEnabledMsg = "Floating Bubble enabled! Drag to any edge.",
            overlayPermissionPrompt = "Allow 'Display over other apps' and return to FalaT.",
            shareChooserTitle = "Share transcript",
            offlineOnDevice = "Offline on device",
            offlineBadge = "100% Offline",
            floatingBubble = "Floating Bubble",
            activeOnScreen = "Active on screen",
            grantOverlay = "Grant overlay",
            shortcutOverApps = "Shortcut over apps",
            autoStopBadge = "Auto stop",
            manualBadge = "Manual",
            tapToDictate = "Tap to dictate",
            preparing = "Preparing...",
            transcribing = "Transcribing...",
            dismiss = "Dismiss",
            importAudio = "Import audio",
            speechLanguageTitle = "Speech language",
            close = "Close",
            actionStop = "Stop",
            actionDictate = "Dictate",
            localOnly = "Local only",
            savingDisabled = "Saving disabled",
            clear = "Clear",
            historyEmpty = "History empty",
            nothingSaved = "Nothing saved yet",
            clearHistoryDialogTitle = "Clear history?",
            clearHistoryDialogBody = "Delete all saved items?",
            delete = "Delete",
            cancel = "Cancel",
            copyDesc = "Copy",
            shareDesc = "Share",
            deleteDesc = "Delete",
            settingsTitle = "Settings",
            accentColorTitle = "Accent Color",
            accentPresetRose = "FalaT Official Rose",
            accentPresetBlue = "Soft Blue",
            accentPresetGreen = "Soft Green",
            accentPresetOrange = "Soft Orange",
            accentPresetLavender = "Soft Lavender",
            accentPresetGray = "Neutral Gray",
            accentCustomOptionLabel = "Custom color",
            accentCustomPickerTitle = "Choose custom color",
            accentHueLabel = "Hue",
            accentShadeLabel = "Brightness and saturation",
            accentApplyLabel = "Apply",
            sectionSpeechEngine = "Speech and Engine",
            appLanguageTitle = "App language",
            systemOptionLabel = "Automatic (System)",
            autoPunctuation = "Auto punctuation",
            stopOnSilence = "Stop on silence",
            pauseLabelPrefix = "Pause",
            keepInRam = "Keep in RAM",
            modelInRam = "Model in RAM",
            modelUnloaded = "Unloaded",
            sectionShortcuts = "Shortcuts",
            overlayAuthorized = "Allowed",
            permissionPending = "Permission needed",
            voiceKeyboard = "Voice Keyboard",
            enabled = "Enabled",
            disabled = "Disabled",
            activate = "Enable",
            select = "Select",
            fixedNotification = "Fixed Notification",
            delayLabelPrefix = "Delay",
            sectionPrivacyHistory = "Privacy and History",
            offlineNoInternet = "100% Offline (no internet)",
            historyLimitTitle = "History limit",
            historyDisabledLabel = "Off",
            historyUpToPrefix = "Up to",
            clearHistoryButton = "Clear History",
            imeKeyboardSwitch = "Keyboard",
            imeTapToSpeakHint = "Tap to speak",
            imeTapToSpeakCta = "Tap to Speak",
            imeStopTranscribeCta = "Stop and Transcribe",
            imeListening = "Listening...",
            imeTextInserted = "Text inserted",
            imeDeleteDesc = "Delete",
            imeEnterDesc = "Enter",
            imeRamUsageDesc = "RAM usage",
            notifTitle = "FalaT Offline",
            notifQuickReady = "Quick notification ready",
            notifTapOneTap = "Tap to dictate in 1 tap",
            notifTapDictate = "Tap to dictate",
            notifBubbleActive = "Floating Bubble active",
            notifBubbleReady = "Floating Bubble ready",
            notifMicReady = "Microphone ready for offline dictation",
            notifActionDictate = "Dictate",
            notifActionClose = "Close",
            bubbleGrantMic = "Microphone permission required",
            bubbleCopiedPrefix = "Copied: ",
            errMicUnavailableShort = "Microphone unavailable",
            errMicPermissionRequired = "Microphone permission required",
            errAudioNotUnderstood = "Audio not understood",
            errAudioTooShort = "Audio too short",
            errInsufficientMemory = "Not enough memory",
            errGenericCouldNotTranscribe = "Could not transcribe",
            errMicFailed = "Could not access microphone.",
            errModelLoadFailed = "Failed to load offline model.",
            errDecodeGeneric = "Could not decode this audio file.",
            errDecodeUnsupported = "Audio format not supported on this device.",
            errDecodePermission = "No permission to read this audio file.",
            statusDecodingAudio = "Decoding audio offline...",
            statusPreparingEngine = "Preparing offline engine..."
        )

        private val ES = AppStrings(
            locale = ResolvedUiLocale.ES,
            navHome = "Inicio",
            navHistory = "Historial",
            navSettings = "Ajustes",
            copiedShort = "Copiado",
            textCopied = "Texto copiado.",
            historyCleared = "Historial borrado.",
            bubbleHidden = "Burbuja flotante oculta.",
            bubbleEnabledMsg = "Burbuja flotante activada. Arrastra a cualquier borde.",
            overlayPermissionPrompt = "Permite 'Mostrar sobre otras apps' y vuelve a FalaT.",
            shareChooserTitle = "Compartir transcripción",
            offlineOnDevice = "Sin conexión en el dispositivo",
            offlineBadge = "100% Offline",
            floatingBubble = "Burbuja Flotante",
            activeOnScreen = "Activa en pantalla",
            grantOverlay = "Permitir superposición",
            shortcutOverApps = "Atajo sobre apps",
            autoStopBadge = "Pausa auto",
            manualBadge = "Manual",
            tapToDictate = "Toca para dictar",
            preparing = "Preparando...",
            transcribing = "Transcribiendo...",
            dismiss = "Cerrar",
            importAudio = "Importar audio",
            speechLanguageTitle = "Idioma del habla",
            close = "Cerrar",
            actionStop = "Detener",
            actionDictate = "Dictar",
            localOnly = "Solo local",
            savingDisabled = "Guardado desactivado",
            clear = "Limpiar",
            historyEmpty = "Historial vacío",
            nothingSaved = "Nada guardado aún",
            clearHistoryDialogTitle = "¿Limpiar historial?",
            clearHistoryDialogBody = "¿Borrar todos los elementos guardados?",
            delete = "Borrar",
            cancel = "Cancelar",
            copyDesc = "Copiar",
            shareDesc = "Compartir",
            deleteDesc = "Eliminar",
            settingsTitle = "Ajustes",
            accentColorTitle = "Accent Color",
            accentPresetRose = "Rosa Oficial FalaT",
            accentPresetBlue = "Azul Suave",
            accentPresetGreen = "Verde Suave",
            accentPresetOrange = "Naranja Suave",
            accentPresetLavender = "Lavanda Suave",
            accentPresetGray = "Gris Neutro",
            accentCustomOptionLabel = "Color personalizado",
            accentCustomPickerTitle = "Elegir color personalizado",
            accentHueLabel = "Tono",
            accentShadeLabel = "Brillo y saturación",
            accentApplyLabel = "Aplicar",
            sectionSpeechEngine = "Voz y Motor",
            appLanguageTitle = "Idioma de la aplicación",
            systemOptionLabel = "Automático (Sistema)",
            autoPunctuation = "Puntuación automática",
            stopOnSilence = "Detener al callar",
            pauseLabelPrefix = "Pausa",
            keepInRam = "Mantener en RAM",
            modelInRam = "Modelo en RAM",
            modelUnloaded = "Descargado",
            sectionShortcuts = "Atajos",
            overlayAuthorized = "Permitida",
            permissionPending = "Permiso pendiente",
            voiceKeyboard = "Teclado de Voz",
            enabled = "Activado",
            disabled = "Desactivado",
            activate = "Activar",
            select = "Seleccionar",
            fixedNotification = "Notificación Fija",
            delayLabelPrefix = "Retraso",
            sectionPrivacyHistory = "Privacidad e Historial",
            offlineNoInternet = "100% Sin conexión",
            historyLimitTitle = "Límite de historial",
            historyDisabledLabel = "Desactivado",
            historyUpToPrefix = "Hasta",
            clearHistoryButton = "Borrar Historial",
            imeKeyboardSwitch = "Teclado",
            imeTapToSpeakHint = "Toca para hablar",
            imeTapToSpeakCta = "Tocar para Hablar",
            imeStopTranscribeCta = "Detener y Transcribir",
            imeListening = "Escuchando...",
            imeTextInserted = "Texto insertado",
            imeDeleteDesc = "Borrar",
            imeEnterDesc = "Enviar",
            imeRamUsageDesc = "Uso de RAM",
            notifTitle = "FalaT Offline",
            notifQuickReady = "Notificación rápida lista",
            notifTapOneTap = "Toca para dictar en 1 toque",
            notifTapDictate = "Toca para dictar",
            notifBubbleActive = "Burbuja flotante activa",
            notifBubbleReady = "Burbuja flotante lista",
            notifMicReady = "Micrófono listo para dictado offline",
            notifActionDictate = "Dictar",
            notifActionClose = "Cerrar",
            bubbleGrantMic = "Permiso de micrófono necesario",
            bubbleCopiedPrefix = "Copiado: ",
            errMicUnavailableShort = "Micrófono no disponible",
            errMicPermissionRequired = "Permiso de micrófono necesario",
            errAudioNotUnderstood = "Audio no entendido",
            errAudioTooShort = "Audio muy corto",
            errInsufficientMemory = "Memoria insuficiente",
            errGenericCouldNotTranscribe = "No se pudo transcribir",
            errMicFailed = "Error al acceder al micrófono.",
            errModelLoadFailed = "No se pudo cargar el modelo offline.",
            errDecodeGeneric = "No se pudo decodificar este archivo.",
            errDecodeUnsupported = "Formato de audio no compatible en este equipo.",
            errDecodePermission = "Sin permiso para leer este archivo.",
            statusDecodingAudio = "Decodificando audio sin conexión...",
            statusPreparingEngine = "Preparando motor offline..."
        )
    }
}
