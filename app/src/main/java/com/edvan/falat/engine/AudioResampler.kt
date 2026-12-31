package com.edvan.falat.engine

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

/** Pure audio DSP utilities converting decoded/captured PCM into 16 kHz mono float32. */
object AudioResampler {

    const val TARGET_SAMPLE_RATE = 16000
    private const val NOISE_FLOOR_DB = -52.0
    private const val SPEECH_CEILING_DB = -10.0
    private const val PERCEPTUAL_GAMMA = 1.30

    /** Convert interleaved PCM-16 little-endian shorts to normalized mono floats in [-1, 1]. */
    fun pcm16InterleavedToMonoFloat(samples: ShortArray, sampleCount: Int, channels: Int): FloatArray {
        if (sampleCount <= 0 || channels <= 0) return FloatArray(0)
        val ch = channels.coerceAtLeast(1)
        val frames = (sampleCount / ch).coerceAtMost(samples.size / ch)
        if (frames <= 0) return FloatArray(0)
        val out = FloatArray(frames)
        val invScale = 1.0f / (32768.0f * ch)
        var inIdx = 0
        for (i in 0 until frames) {
            var acc = 0.0f
            for (c in 0 until ch) {
                acc += samples[inIdx++]
            }
            out[i] = (acc * invScale).coerceIn(-1.0f, 1.0f)
        }
        return out
    }

    /** Convert single-channel PCM-16 chunk directly to normalized float32. */
    fun pcm16MonoToFloat(samples: ShortArray, count: Int = samples.size): FloatArray {
        val len = count.coerceIn(0, samples.size)
        val out = FloatArray(len)
        for (i in 0 until len) {
            out[i] = (samples[i] / 32768.0f).coerceIn(-1.0f, 1.0f)
        }
        return out
    }

    /** Linearly resample mono float audio from [srcRate] Hz to 16 kHz. */
    fun resampleTo16k(mono: FloatArray, srcRate: Int): FloatArray {
        if (mono.isEmpty() || srcRate <= 0) return FloatArray(0)
        if (srcRate == TARGET_SAMPLE_RATE) return mono

        val ratio = srcRate.toDouble() / TARGET_SAMPLE_RATE.toDouble()
        val outLen = ((mono.size.toDouble() * TARGET_SAMPLE_RATE) / srcRate).toInt().coerceAtLeast(1)
        val out = FloatArray(outLen)
        val lastIdx = mono.size - 1
        for (i in 0 until outLen) {
            val pos = i * ratio
            val idx0 = pos.toInt().coerceIn(0, lastIdx)
            val idx1 = (idx0 + 1).coerceAtMost(lastIdx)
            val frac = (pos - idx0).toFloat()
            out[i] = mono[idx0] + (mono[idx1] - mono[idx0]) * frac
        }
        return out
    }

    /**
     * Perceptual visual meter level in [0f, 1f] mapped via dBFS with calibrated noise floor
     * and gentle gamma curve so silence remains calm while each speech syllable responds crisply.
     */
    fun normalizedLevel(samples: ShortArray, count: Int): Float {
        if (count <= 0) return 0f
        val len = count.coerceAtMost(samples.size)
        var sumSq = 0.0
        for (i in 0 until len) {
            val s = samples[i] / 32768.0
            sumSq += s * s
        }
        val rms = sqrt(sumSq / len)
        if (rms <= 1e-6) return 0f
        val db = 20.0 * log10(rms)
        val norm = ((db - NOISE_FLOOR_DB) / (SPEECH_CEILING_DB - NOISE_FLOOR_DB)).coerceIn(0.0, 1.0)
        return norm.pow(PERCEPTUAL_GAMMA).toFloat().coerceIn(0f, 1f)
    }

    /** Compute peak normalized amplitude of float samples for signal checks. */
    fun peakAmplitude(samples: FloatArray): Float {
        var peak = 0f
        for (s in samples) {
            val a = abs(s)
            if (a > peak) peak = a
        }
        return peak
    }
}
