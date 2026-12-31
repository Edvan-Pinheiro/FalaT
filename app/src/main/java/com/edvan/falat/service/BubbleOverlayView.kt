package com.edvan.falat.service

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.SweepGradient
import android.view.View
import android.view.animation.LinearInterpolator
import com.edvan.falat.R

/** Hardware-light custom Canvas orb for the Floating Bubble with glowing #F43F8E animations. */
class BubbleOverlayView(context: Context) : View(context) {

    enum class VisualMode { IDLE, LISTENING, TRANSCRIBING }

    private val density = context.resources.displayMetrics.density
    private fun dp(v: Float): Float = v * density

    private val markBitmap: Bitmap? = BitmapFactory.decodeResource(resources, R.drawable.ic_falat_mark)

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
        color = Color.parseColor("#F43F8E")
        style = Paint.Style.STROKE
        strokeWidth = dp(3f)
    }
    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F43F8E")
        style = Paint.Style.FILL
    }
    private val spinnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = dp(3.2f)
    }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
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
                haloPaint.alpha = (55 + (80 * audioLevel)).toInt().coerceIn(30, 145)
                canvas.drawCircle(cx, cy, orbRadius + ringExpand, haloPaint)

                canvas.drawCircle(cx, cy, orbRadius, bgPaint)
                shadowGlowPaint.color = Color.parseColor("#F43F8E")
                shadowGlowPaint.strokeWidth = dp(2.8f)
                shadowGlowPaint.alpha = 255
                canvas.drawCircle(cx, cy, orbRadius - dp(1.4f), shadowGlowPaint)
            }
            VisualMode.TRANSCRIBING -> {
                haloPaint.alpha = 40
                canvas.drawCircle(cx, cy, orbRadius + dp(5f), haloPaint)
                canvas.drawCircle(cx, cy, orbRadius, bgPaint)

                spinnerPaint.strokeWidth = dp(3.4f)
                spinnerPaint.shader = SweepGradient(
                    cx,
                    cy,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.parseColor("#66F43F8E"),
                        Color.parseColor("#F43F8E"),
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

        // Centered high-contrast T+megaphone logo mark
        markBitmap?.let { bmp ->
            val iconHalf = (orbRadius * 0.62f).toInt()
            iconDstRect.set(
                (cx - iconHalf).toInt(),
                (cy - iconHalf).toInt(),
                (cx + iconHalf).toInt(),
                (cy + iconHalf).toInt()
            )
            canvas.drawBitmap(bmp, null, iconDstRect, iconPaint)
        }
    }
}
