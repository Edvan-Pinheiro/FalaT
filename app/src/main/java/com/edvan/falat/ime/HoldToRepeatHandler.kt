package com.edvan.falat.ime

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Accelerating hold-to-repeat timer for continuous Backspace deletion without blocking the UI thread. */
class HoldToRepeatHandler(
    private val initialDelayMs: Long = 300L,
    private val baseIntervalMs: Long = 55L,
    private val minIntervalMs: Long = 28L,
    private val rampSteps: Int = 10
) {
    private var repeatJob: Job? = null

    val isRepeating: Boolean
        get() = repeatJob?.isActive == true

    /** Computes progressively faster repeat interval as the user keeps holding Backspace. */
    fun intervalForStep(step: Int): Long {
        if (step <= 0 || rampSteps <= 0) return baseIntervalMs
        val progress = step.coerceAtMost(rampSteps).toFloat() / rampSteps.toFloat()
        return (baseIntervalMs - ((baseIntervalMs - minIntervalMs) * progress)).toLong()
            .coerceIn(minIntervalMs, baseIntervalMs)
    }

    /** Fires immediately once, then repeats continuously after [initialDelayMs] with smooth acceleration. */
    fun start(
        scope: CoroutineScope,
        onAction: (step: Int) -> Unit
    ) {
        stop()
        onAction(0)
        repeatJob = scope.launch {
            delay(initialDelayMs)
            var step = 0
            while (isActive) {
                step++
                onAction(step)
                delay(intervalForStep(step))
            }
        }
    }

    fun stop() {
        repeatJob?.cancel()
        repeatJob = null
    }
}
