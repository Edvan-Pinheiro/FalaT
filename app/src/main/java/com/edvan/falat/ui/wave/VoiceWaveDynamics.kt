package com.edvan.falat.ui.wave

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Shared 60fps organic voice-waveform dynamics shared by the IME [VoiceWaveView] and Compose Home visualizer.
 * Combines asymmetric attack/decay envelope smoothing, a sliding temporal history ring buffer so center
 * bars react instantaneously while side bars ripple outward with slight lag, and subtle harmonic modulation.
 */
class VoiceWaveDynamics(
    val barCount: Int = 18,
    private val historyCapacity: Int = 24
) {
    val barAmplitudes: FloatArray = FloatArray(barCount)
    val barAlphas: FloatArray = FloatArray(barCount)

    private val history: FloatArray = FloatArray(historyCapacity)
    private var historyHead: Int = 0
    private var historyStepAccumSec: Float = 0f
    private var smoothedEnvelope: Float = 0f
    private var phaseRad: Float = 0f

    fun reset() {
        smoothedEnvelope = 0f
        phaseRad = 0f
        historyStepAccumSec = 0f
        historyHead = 0
        history.fill(0f)
        for (i in 0 until barCount) {
            val centerBell = bellForIndex(i)
            barAmplitudes[i] = 0f
            barAlphas[i] = 0.28f + 0.10f * centerBell
        }
    }

    fun hasResidualMotion(): Boolean = smoothedEnvelope > 0.008f || barAmplitudes.any { it > 0.01f }

    /**
     * Advance waveform simulation by [dtSeconds] toward [targetLevel] in [0f, 1f].
     */
    fun step(
        dtSeconds: Float,
        targetLevel: Float,
        isListening: Boolean,
        isBusy: Boolean
    ) {
        val dt = dtSeconds.coerceIn(0.001f, 0.05f)
        val clampedTarget = targetLevel.coerceIn(0f, 1f)

        val desired = when {
            isListening -> clampedTarget
            isBusy -> 0.24f + 0.08f * ((sin(phaseRad.toDouble() * 1.35) + 1.0) * 0.5).toFloat()
            else -> 0f
        }

        // Fast attack captures syllable peaks immediately; slower exponential decay keeps pauses fluid
        val tauSec = when {
            !isListening && !isBusy -> DECAY_IDLE_TAU_SEC
            desired > smoothedEnvelope -> ATTACK_TAU_SEC
            else -> DECAY_TAU_SEC
        }
        val alpha = 1f - exp((-dt / tauSec).toDouble()).toFloat()
        smoothedEnvelope = (smoothedEnvelope + (desired - smoothedEnvelope) * alpha).coerceIn(0f, 1f)

        val phaseSpeed = if (isListening || isBusy) 4.4f else 1.5f
        phaseRad = ((phaseRad + dt * phaseSpeed) % (2.0 * PI)).toFloat()

        // Push samples into ring buffer at ~45 Hz for smooth center-outward wave propagation
        historyStepAccumSec += dt
        if (historyStepAccumSec >= HISTORY_STEP_SEC) {
            val steps = (historyStepAccumSec / HISTORY_STEP_SEC).toInt().coerceAtMost(4)
            historyStepAccumSec -= steps * HISTORY_STEP_SEC
            repeat(steps) {
                historyHead = (historyHead + 1) % historyCapacity
                history[historyHead] = smoothedEnvelope
            }
        }

        for (i in 0 until barCount) {
            val normDist = normDistance(i)
            val centerBell = 1f - 0.52f * normDist * normDist
            val lagSteps = normDist * (historyCapacity * 0.42f)
            val delayedEnergy = sampleHistoryInterpolated(lagSteps)

            val waveHarmonic = (
                0.76 + 0.24 * (
                    0.60 * sin(phaseRad + normDist * 3.5) +
                        0.40 * cos(phaseRad * 1.6 - i * 0.65)
                    )
                ).toFloat()

            val activeContribution = (delayedEnergy * centerBell * waveHarmonic).coerceIn(0f, 1f)
            val amp = when {
                isListening -> {
                    val quietBreath = (0.03f + 0.03f * (0.5f + 0.5f * sin((phaseRad * 0.9f + i * 0.42f).toDouble())).toFloat()) * centerBell
                    maxOf(activeContribution, quietBreath)
                }
                isBusy -> {
                    val pulseWave = ((sin((phaseRad + i * 0.45f).toDouble()) + 1.0) * 0.5).toFloat()
                    (0.14f + 0.24f * pulseWave * centerBell).coerceIn(0f, 1f)
                }
                else -> activeContribution * 0.9f
            }.coerceIn(0f, 1f)

            barAmplitudes[i] = amp
            barAlphas[i] = if (!isListening && !isBusy && amp < 0.02f) {
                0.28f + 0.10f * centerBell
            } else {
                (0.42f + 0.58f * amp.toDouble().pow(0.85).toFloat()).coerceIn(0.32f, 1.0f)
            }
        }
    }

    private fun normDistance(index: Int): Float {
        if (barCount <= 1) return 0f
        val mid = (barCount - 1) / 2f
        return (abs(index - mid) / mid).coerceIn(0f, 1f)
    }

    private fun bellForIndex(index: Int): Float {
        val d = normDistance(index)
        return 1f - 0.52f * d * d
    }

    private fun sampleHistoryInterpolated(lagSteps: Float): Float {
        val idx0Lag = lagSteps.toInt().coerceIn(0, historyCapacity - 1)
        val idx1Lag = (idx0Lag + 1).coerceAtMost(historyCapacity - 1)
        val frac = lagSteps - idx0Lag

        val slot0 = (historyHead - idx0Lag + historyCapacity) % historyCapacity
        val slot1 = (historyHead - idx1Lag + historyCapacity) % historyCapacity
        return history[slot0] + (history[slot1] - history[slot0]) * frac
    }

    companion object {
        private const val ATTACK_TAU_SEC = 0.038f
        private const val DECAY_TAU_SEC = 0.215f
        private const val DECAY_IDLE_TAU_SEC = 0.145f
        private const val HISTORY_STEP_SEC = 0.022f
    }
}
