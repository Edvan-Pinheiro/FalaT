package com.edvan.falat.data

import kotlinx.coroutines.CancellationException

/** Friendly UI outcome returned after stripping all technical/JNI/C++ error details. */
data class FriendlyErrorResult(
    val isCancellation: Boolean,
    val userMessage: String
)

/** Centralized safety mapper preventing internal C++/JNI/Java exceptions from leaking into UI. */
object FriendlyErrorMapper {

    fun map(
        throwable: Throwable? = null,
        rawMessage: String? = null,
        strings: AppStrings
    ): FriendlyErrorResult {
        if (hasCause<CancellationException>(throwable)) {
            return FriendlyErrorResult(isCancellation = true, userMessage = "")
        }

        val combined = buildString {
            if (!rawMessage.isNullOrBlank()) append(rawMessage).append(' ')
            var cur = throwable
            var depth = 0
            while (cur != null && depth < 6) {
                cur.message?.let { append(it).append(' ') }
                cur = cur.cause
                depth++
            }
        }.trim().lowercase()

        if (combined.contains("aborted") ||
            combined.contains("transcribe_aborted") ||
            combined.contains("cancelled") ||
            combined.contains("canceled") ||
            combined.contains("cancelad")
        ) {
            return FriendlyErrorResult(isCancellation = true, userMessage = "")
        }

        if (hasCause<OutOfMemoryError>(throwable) ||
            combined.contains("out of memory") ||
            combined.contains("outofmemory") ||
            combined.contains("enomem") ||
            combined.contains("oom") ||
            combined.contains("memória") ||
            combined.contains("memoria") ||
            combined.contains("memory") ||
            combined.contains("load failed") ||
            combined.contains("falha ao carregar") ||
            combined.contains("failed to load") ||
            combined.contains("session init failed") ||
            combined.contains("session_init")
        ) {
            return FriendlyErrorResult(isCancellation = false, userMessage = strings.errInsufficientMemory)
        }

        if (combined.contains("muito curto") ||
            combined.contains("too short") ||
            combined.contains("muy corto") ||
            combined.contains("min_audio") ||
            combined.contains("perto do microfone") ||
            combined.contains("closer to the mic") ||
            combined.contains("cerca del micrófono")
        ) {
            return FriendlyErrorResult(isCancellation = false, userMessage = strings.errAudioTooShort)
        }

        if (hasCause<SecurityException>(throwable) ||
            combined.contains("permission") ||
            combined.contains("permiss") ||
            combined.contains("permiso") ||
            combined.contains("record_audio")
        ) {
            return FriendlyErrorResult(isCancellation = false, userMessage = strings.errMicPermissionRequired)
        }

        if (combined.contains("output truncated") ||
            combined.contains("decode hit") ||
            combined.contains("context limit") ||
            combined.contains("repetition") ||
            combined.contains("nenhuma fala") ||
            combined.contains("no speech") ||
            combined.contains("no se detect") ||
            combined.contains("formato") ||
            combined.contains("não suportado") ||
            combined.contains("not supported") ||
            combined.contains("no compatible") ||
            combined.contains("decodificar") ||
            combined.contains("could not decode") ||
            combined.contains("arquivo de áudio vazio") ||
            combined.contains("empty audio")
        ) {
            return FriendlyErrorResult(isCancellation = false, userMessage = strings.errAudioNotUnderstood)
        }

        if (combined.contains("audiorecord") ||
            combined.contains("state_initialized") ||
            combined.contains("microfone") ||
            combined.contains("microphone") ||
            combined.contains("micrófono")
        ) {
            return FriendlyErrorResult(isCancellation = false, userMessage = strings.errMicUnavailableShort)
        }

        return FriendlyErrorResult(isCancellation = false, userMessage = strings.errGenericCouldNotTranscribe)
    }

    private inline fun <reified T : Throwable> hasCause(t: Throwable?): Boolean {
        var cur = t
        var depth = 0
        while (cur != null && depth < 8) {
            if (cur is T) return true
            cur = cur.cause
            depth++
        }
        return false
    }
}
