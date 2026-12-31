package com.edvan.falat.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class AudioResamplerTest {

    @Test
    fun stereoToMonoDownmixesAverageCleanly() {
        val stereo = shortArrayOf(10000, -10000, 16384, 16384, -32768, 0)
        val mono = AudioResampler.pcm16InterleavedToMonoFloat(stereo, stereo.size, channels = 2)
        assertEquals(3, mono.size)
        assertEquals(0.0f, mono[0], 1e-4f)
        assertEquals(0.5f, mono[1], 1e-4f)
        assertEquals(-0.5f, mono[2], 1e-4f)
    }

    @Test
    fun resample48kTo16kProducesOneThirdSamplesAndPreservesTone() {
        val srcRate = 48000
        val srcSamples = 48000 // 1 second
        val input = FloatArray(srcSamples) { i ->
            sin(2.0 * PI * 440.0 * i / srcRate).toFloat() * 0.5f
        }
        val out = AudioResampler.resampleTo16k(input, srcRate)
        assertEquals(16000, out.size)
        val peak = AudioResampler.peakAmplitude(out)
        assertTrue("Expected preserved amplitude ~0.5, got $peak", peak > 0.45f && peak <= 0.51f)
    }

    @Test
    fun normalizedLevelStaysBoundedInZeroToOne() {
        assertEquals(0f, AudioResampler.normalizedLevel(shortArrayOf(0, 0, 0), 3), 1e-5f)
        val maxSamples = ShortArray(256) { Short.MAX_VALUE }
        assertEquals(1.0f, AudioResampler.normalizedLevel(maxSamples, maxSamples.size), 1e-5f)

        // Quiet room floor (-55 dBFS) remains silent/low while conversational speech (-22 dBFS) responds clearly
        val quietFloor = ShortArray(256) { 55 }
        val speechRms = ShortArray(256) { 2600 }
        val quietLevel = AudioResampler.normalizedLevel(quietFloor, quietFloor.size)
        val speechLevel = AudioResampler.normalizedLevel(speechRms, speechRms.size)
        assertTrue("Quiet room floor should stay very low ($quietLevel)", quietLevel < 0.05f)
        assertTrue("Speech RMS should show lively perceptual level ($speechLevel)", speechLevel > 0.55f)
    }

    @Test
    fun invalidInputsReturnEmptySafely() {
        assertEquals(0, AudioResampler.pcm16InterleavedToMonoFloat(shortArrayOf(1, 2), 0, 2).size)
        assertEquals(0, AudioResampler.pcm16InterleavedToMonoFloat(shortArrayOf(1, 2), 2, 0).size)
        assertEquals(0, AudioResampler.resampleTo16k(floatArrayOf(0.1f), 0).size)
    }

    @Test
    fun wavParserDecodes16kPcmCleanly() {
        val sampleCount = 1600
        val bytes = java.nio.ByteBuffer.allocate(44 + sampleCount * 2)
            .order(java.nio.ByteOrder.LITTLE_ENDIAN)
        bytes.put("RIFF".toByteArray(Charsets.US_ASCII))
        bytes.putInt(36 + sampleCount * 2)
        bytes.put("WAVE".toByteArray(Charsets.US_ASCII))
        bytes.put("fmt ".toByteArray(Charsets.US_ASCII))
        bytes.putInt(16)
        bytes.putShort(1) // PCM
        bytes.putShort(1) // Mono
        bytes.putInt(16000)
        bytes.putInt(32000)
        bytes.putShort(2)
        bytes.putShort(16)
        bytes.put("data".toByteArray(Charsets.US_ASCII))
        bytes.putInt(sampleCount * 2)
        repeat(sampleCount) { i ->
            val v = (sin(2.0 * PI * 440.0 * i / 16000.0) * 16384.0).toInt().toShort()
            bytes.putShort(v)
        }
        val parsed = OfflineAudioDecoder.decodeWavBytesTo16kMono(bytes.array()).getOrThrow()
        assertEquals(sampleCount, parsed.size)
        assertTrue(AudioResampler.peakAmplitude(parsed) > 0.45f)
    }
}
