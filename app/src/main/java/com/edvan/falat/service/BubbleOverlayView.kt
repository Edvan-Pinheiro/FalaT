package com.edvan.falat.service

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.SweepGradient
import android.graphics.drawable.Drawable
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import com.edvan.falat.R
import com.edvan.falat.ui.theme.AccentPalette
import com.edvan.falat.ui.theme.AccentPreset

/** Hardware-light custom Canvas orb for the Floating Bubble with dynamic accent wave animations. */
class BubbleOverlayView(context: Context) : View(context) {

    enum class VisualMode { IDLE, LISTENING, TRANSCRIBING }

    private val density = context.resources.displayMetrics.density
    private fun dp(v: Float): Float = v * density

    private val baseMarkDrawable: Drawable? =
        ContextCompat.getDrawable(context, R.drawable.ic_falat_mark_base)?.mutate()
    private val wavesMarkDrawable: Drawable? =
        ContextCompat.getDrawable(context, R.drawable.ic_falat_mark_waves)?.mutate()

    private var accentColorArgb: Int = AccentPreset.ROSE.argb
    private var mode: VisualMode = VisualMode.IDLE
    private var audioLevel: Float = 0f
    private var animPhase: Float = 0f

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#12141D")
        style = Paint.Style.FILL
    }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2A2E42")
        style = Paint.Style.STROKE
        strokeWidth = dp(1.5f)
    }
    private val shadowGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColorArgb
        style = Paint.Style.STROKE
        strokeWidth = dp(3f)
    }
    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColorArgb
        style = Paint.Style.FILL
    }
    private val spinnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = dp(3.2f)
    }
    private val arcRect = RectF()
    private val iconDstRect = Rect()

    private val animator = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 1500L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            animPhase = it.animatedValue as Float
            if (mode != VisualMode.IDLE) {
                invalidate()
            }
        }
    }

    init {
        wavesMarkDrawable?.let { DrawableCompat.setTint(it, accentColorArgb) }
    }

    fun setAccentColor(argb: Int) {
        val opaque = AccentPalette.opaque(argb)
        if (accentColorArgb == opaque) return
        accentColorArgb = opaque
        shadowGlowPaint.color = opaque
        haloPaint.color = opaque
        wavesMarkDrawable?.let { DrawableCompat.setTint(it, opaque) }
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (mode != VisualMode.IDLE && !animator.isStarted) {
            animator.start()
        }
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    fun updateState(newMode: VisualMode, level: Float = 0f) {
        val changed = mode != newMode || (newMode == VisualMode.LISTENING && kotlin.math.abs(audioLevel - level) > 0.02f)
        mode = newMode
        audioLevel = level.coerceIn(0f, 1f)
        if (newMode == VisualMode.IDLE) {
            animator.cancel()
        } else if (!animator.isRunning) {
            animator.start()
        }
        if (changed) invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val orbRadius = dp(26f)

        when (mode) {
            VisualMode.IDLE -> {
                canvas.drawCircle(cx, cy, orbRadius, bgPaint)
                canvas.drawCircle(cx, cy, orbRadius - dp(0.75f), rimPaint)
            }
            VisualMode.LISTENING -> {
                val pulse = ((kotlin.math.sin(Math.toRadians(animPhase.toDouble())) + 1.0) * 0.5).toFloat()
                val ringExpand = dp(4f) + dp(8f) * (0.35f * pulse + 0.65f * audioLevel)
                haloPaint.color = accentColorArgb
                haloPaint.alpha = (55 + (80 * audioLevel)).toInt().coerceIn(30, 145)
                canvas.drawCircle(cx, cy, orbRadius + ringExpand, haloPaint)

                canvas.drawCircle(cx, cy, orbRadius, bgPaint)
                shadowGlowPaint.color = accentColorArgb
                shadowGlowPaint.strokeWidth = dp(2.8f)
                shadowGlowPaint.alpha = 255
                canvas.drawCircle(cx, cy, orbRadius - dp(1.4f), shadowGlowPaint)
            }
            VisualMode.TRANSCRIBING -> {
                haloPaint.color = accentColorArgb
                haloPaint.alpha = 40
                canvas.drawCircle(cx, cy, orbRadius + dp(5f), haloPaint)
                canvas.drawCircle(cx, cy, orbRadius, bgPaint)

                spinnerPaint.strokeWidth = dp(3.4f)
                spinnerPaint.shader = SweepGradient(
                    cx,
                    cy,
                    intArrayOf(
                        Color.TRANSPARENT,
                        AccentPalette.withAlpha(accentColorArgb, 0x66),
                        accentColorArgb,
                        Color.WHITE
                    ),
                    floatArrayOf(0f, 0.45f, 0.85f, 1f)
                )
                arcRect.set(
                    cx - orbRadius + dp(1.8f),
                    cy - orbRadius + dp(1.8f),
                    cx + orbRadius - dp(1.8f),
                    cy + orbRadius - dp(1.8f)
                )
                canvas.save()
                canvas.rotate(animPhase, cx, cy)
                canvas.drawArc(arcRect, 0f, 300f, false, spinnerPaint)
                canvas.restore()
            }
        }

        // Two-layer vector mark: T + megaphone remain pure white while the two waves use accentColorArgb
        val iconHalf = (orbRadius * 0.62f).toInt()
        iconDstRect.set(
            (cx - iconHalf).toInt(),
            (cy - iconHalf).toInt(),
            (cx + iconHalf).toInt(),
            (cy + iconHalf).toInt()
        )
        baseMarkDrawable?.apply {
            bounds = iconDstRect
            draw(canvas)
        }
        wavesMarkDrawable?.apply {
            bounds = iconDstRect
            draw(canvas)
        }
    }
}
