package com.edvan.falat.ime

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.Choreographer
import android.view.View
import com.edvan.falat.ui.wave.VoiceWaveDynamics

/**
 * High-contrast 60fps canvas waveform rendered in pure #FF2E88 with soft bloom glow
 * and zero layout relayout overhead inside [FalaTImeService].
 */
internal class VoiceWaveView(context: Context) : View(context) {

    private val density = resources.displayMetrics.density
    private fun dpF(v: Float): Float = v * density

    private val dynamics = VoiceWaveDynamics(barCount = BAR_COUNT)
    private var isListening = false
    private var isBusy = false
    private var targetLevel = 0f

    private var frameScheduled = false
    private var lastFrameNanos = 0L
    private var activeAccentArgb: Int = PINK_ACTIVE

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = activeAccentArgb
        style = Paint.Style.FILL
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = activeAccentArgb
        style = Paint.Style.FILL
    }
    private val barRect = RectF()
    private val glowRect = RectF()

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            frameScheduled = false
            val dtSec = if (lastFrameNanos == 0L) {
                0.016f
            } else {
                ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            }
            lastFrameNanos = frameTimeNanos

            dynamics.step(
                dtSeconds = dtSec,
                targetLevel = targetLevel,
                isListening = isListening,
                isBusy = isBusy
            )
            invalidate()

            if (isAttachedToWindow && (isListening || isBusy || dynamics.hasResidualMotion())) {
                scheduleNextFrame()
            } else {
                lastFrameNanos = 0L
            }
        }
    }

    init {
        dynamics.reset()
    }

    fun setAccentColor(argb: Int) {
        val opaque = argb or 0xFF000000.toInt()
        if (activeAccentArgb == opaque) return
        activeAccentArgb = opaque
        barPaint.color = opaque
        glowPaint.color = opaque
        invalidate()
    }

    fun updateState(listening: Boolean, busy: Boolean, level: Float = 0f) {
        isListening = listening
        isBusy = busy
        targetLevel = level.coerceIn(0f, 1f)

        if (!listening && !busy && !dynamics.hasResidualMotion()) {
            dynamics.step(0.016f, 0f, isListening = false, isBusy = false)
            invalidate()
            return
        }
        if (isAttachedToWindow) {
            scheduleNextFrame()
        } else {
            dynamics.step(0.016f, targetLevel, isListening = listening, isBusy = busy)
            invalidate()
        }
    }

    fun stop() {
        isListening = false
        isBusy = false
        targetLevel = 0f
        removeCallbacksSafe()
        dynamics.reset()
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (isListening || isBusy || dynamics.hasResidualMotion()) {
            scheduleNextFrame()
        }
    }

    override fun onDetachedFromWindow() {
        removeCallbacksSafe()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val count = dynamics.barCount
        val barWidth = dpF(4.2f)
        val gap = dpF(5.5f)
        val totalSpan = count * barWidth + (count - 1) * gap
        val startX = (w - totalSpan) * 0.5f
        val cy = h * 0.5f
        val minBarH = dpF(5f)
        val maxBarH = (h - dpF(4f)).coerceAtLeast(minBarH + dpF(4f))
        val cornerRadius = barWidth * 0.5f

        for (i in 0 until count) {
            val amp = dynamics.barAmplitudes[i]
            val alpha = dynamics.barAlphas[i]
            val barH = minBarH + (maxBarH - minBarH) * amp
            val x = startX + i * (barWidth + gap)
            val top = cy - barH * 0.5f
            val bottom = cy + barH * 0.5f

            if (amp > 0.12f) {
                glowPaint.alpha = (amp * 70f).toInt().coerceIn(0, 85)
                val padX = dpF(2.0f)
                val padY = dpF(2.2f)
                glowRect.set(x - padX, top - padY, x + barWidth + padX, bottom + padY)
                canvas.drawRoundRect(glowRect, cornerRadius + padX, cornerRadius + padX, glowPaint)
            }

            barPaint.alpha = (alpha * 255f).toInt().coerceIn(60, 255)
            barRect.set(x, top, x + barWidth, bottom)
            canvas.drawRoundRect(barRect, cornerRadius, cornerRadius, barPaint)
        }
    }

    private fun scheduleNextFrame() {
        if (frameScheduled) return
        frameScheduled = true
        runCatching {
            Choreographer.getInstance().postFrameCallback(frameCallback)
        }.onFailure {
            frameScheduled = false
        }
    }

    private fun removeCallbacksSafe() {
        if (frameScheduled) {
            runCatching { Choreographer.getInstance().removeFrameCallback(frameCallback) }
            frameScheduled = false
        }
        lastFrameNanos = 0L
    }

    companion object {
        private const val BAR_COUNT = 18
        private val PINK_ACTIVE = Color.parseColor("#FF2E88")
    }
}
