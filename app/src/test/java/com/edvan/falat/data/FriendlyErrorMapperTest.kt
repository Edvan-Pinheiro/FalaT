package com.edvan.falat.data

import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FriendlyErrorMapperTest {

    private val pt = AppStrings.forLocale(ResolvedUiLocale.PT_BR)
    private val en = AppStrings.forLocale(ResolvedUiLocale.EN)
    private val es = AppStrings.forLocale(ResolvedUiLocale.ES)

    @Test
    fun exactMusicTruncatedDecodeErrorMapsToFriendlyMessageWithoutTechnicalLeak() {
        val raw = "transcribe_run failed: output truncated: decode hit the context limit"
        val resPt = FriendlyErrorMapper.map(IllegalStateException(raw), raw, pt)
        val resEn = FriendlyErrorMapper.map(IllegalStateException(raw), raw, en)
        val resEs = FriendlyErrorMapper.map(IllegalStateException(raw), raw, es)

        assertFalse(resPt.isCancellation)
        assertEquals("Áudio não compreendido", resPt.userMessage)
        assertEquals("Audio not understood", resEn.userMessage)
        assertEquals("Audio no entendido", resEs.userMessage)
        assertFalse(resPt.userMessage.contains("transcribe_run", ignoreCase = true))
        assertFalse(resPt.userMessage.contains("decode", ignoreCase = true))
    }

    @Test
    fun repetitionAndEmptySpeechMapToAudioNotUnderstood() {
        val rep = FriendlyErrorMapper.map(rawMessage = "transcribe_run failed: repetition loop", strings = pt)
        assertEquals("Áudio não compreendido", rep.userMessage)

        val empty = FriendlyErrorMapper.map(rawMessage = "Nenhuma fala reconhecida no trecho.", strings = en)
        assertEquals("Audio not understood", empty.userMessage)
    }

    @Test
    fun shortAudioAndPermissionsAndBusyMicMapCleanly() {
        assertEquals(
            "Áudio muito curto",
            FriendlyErrorMapper.map(rawMessage = "Fale um pouco mais perto do microfone.", strings = pt).userMessage
        )
        assertEquals(
            "Audio too short",
            FriendlyErrorMapper.map(rawMessage = "Áudio muito curto para transcrever.", strings = en).userMessage
        )
        assertEquals(
            "Audio muy corto",
            FriendlyErrorMapper.map(rawMessage = "min_audio sample threshold", strings = es).userMessage
        )

        assertEquals(
            "Permissão do microfone necessária",
            FriendlyErrorMapper.map(SecurityException("RECORD_AUDIO"), strings = pt).userMessage
        )
        assertEquals(
            "Microphone permission required",
            FriendlyErrorMapper.map(SecurityException("RECORD_AUDIO"), strings = en).userMessage
        )
        assertEquals(
            "Permiso de micrófono necesario",
            FriendlyErrorMapper.map(SecurityException("RECORD_AUDIO"), strings = es).userMessage
        )

        assertEquals(
            "Microfone indisponível",
            FriendlyErrorMapper.map(IllegalStateException("AudioRecord STATE_INITIALIZED error"), strings = pt).userMessage
        )
        assertEquals(
            "Microphone unavailable",
            FriendlyErrorMapper.map(IllegalStateException("AudioRecord busy"), strings = en).userMessage
        )
        assertEquals(
            "Micrófono no disponible",
            FriendlyErrorMapper.map(IllegalStateException("AudioRecord error"), strings = es).userMessage
        )
    }

    @Test
    fun oomAndLoadFailuresAndCancellationsAndFallbacksBehaveCorrectly() {
        assertEquals(
            "Memória insuficiente",
            FriendlyErrorMapper.map(OutOfMemoryError("Java heap"), strings = pt).userMessage
        )
        assertEquals(
            "Not enough memory",
            FriendlyErrorMapper.map(rawMessage = "ASR FD load failed: ENOMEM", strings = en).userMessage
        )
        assertEquals(
            "Memoria insuficiente",
            FriendlyErrorMapper.map(rawMessage = "transcribe_session_init failed", strings = es).userMessage
        )

        val cancelEx = FriendlyErrorMapper.map(CancellationException("user stopped"), strings = pt)
        assertTrue(cancelEx.isCancellation)
        assertTrue(cancelEx.userMessage.isEmpty())

        val abortRaw = FriendlyErrorMapper.map(IllegalStateException("TRANSCRIBE_ABORTED"), strings = en)
        assertTrue(abortRaw.isCancellation)

        assertEquals(
            "Não foi possível transcrever",
            FriendlyErrorMapper.map(RuntimeException("NullPointerException in native bridge 0xFF"), strings = pt).userMessage
        )
        assertEquals(
            "Could not transcribe",
            FriendlyErrorMapper.map(RuntimeException("unexpected xyz"), strings = en).userMessage
        )
        assertEquals(
            "No se pudo transcribir",
            FriendlyErrorMapper.map(RuntimeException("unexpected xyz"), strings = es).userMessage
        )
    }
}
