package com.edvan.falat.service

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.text.TextUtils
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.PendingIntentCompat
import androidx.core.app.ServiceCompat
import com.edvan.falat.MainActivity
import com.edvan.falat.R
import com.edvan.falat.FalaTApp
import com.edvan.falat.data.AppStrings
import com.edvan.falat.data.DictationSource
import com.edvan.falat.data.DictationState
import com.edvan.falat.data.FriendlyErrorMapper
import com.edvan.falat.system.ClipboardHelper
import com.edvan.falat.ui.theme.AccentPalette
import com.edvan.falat.ui.theme.AccentPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot

/** First-class Floating Bubble overlay + fixed notification quick dictation service. */
class OverlayDictationService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var coordinator: com.edvan.falat.engine.DictationCoordinator
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var bubbleView: BubbleOverlayView? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var dismissView: FrameLayout? = null
    private var dismissParams: WindowManager.LayoutParams? = null
    private var resultChipView: TextView? = null
    private var resultChipParams: WindowManager.LayoutParams? = null

    private var stateJob: Job? = null
    private var configJob: Job? = null
    private var lastNotifSubtitle: String = ""
    private var hideChipRunnable: Runnable? = null
    private var fixedNotifOnlyMode: Boolean = false
    private var activeAccent = AccentPalette.paletteFor(AccentPreset.ROSE.argb)

    private fun strings(): AppStrings =
        AppStrings.forContext(this, coordinator.config.value.appLanguage)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        coordinator = (applicationContext as FalaTApp).coordinator
        activeAccent = AccentPalette.resolveFromConfig(coordinator.config.value)
        createNotificationChannel()
        observeCoordinatorState()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_SHOW_BUBBLE
        when (action) {
            ACTION_HIDE_ALL -> {
                removeBubbleViews()
                isBubbleVisibleFlow.value = false
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_HIDE_BUBBLE -> {
                removeBubbleViews()
                isBubbleVisibleFlow.value = false
                if (!coordinator.config.value.fixedNotificationEnabled) {
                    stopForegroundCompat()
                    stopSelf()
                } else {
                    fixedNotifOnlyMode = true
                    promoteForegroundNotification(strings().notifQuickReady)
                }
                return START_STICKY
            }
            ACTION_SHOW_FIXED_NOTIFICATION -> {
                fixedNotifOnlyMode = true
                promoteForegroundNotification(strings().notifTapOneTap)
                return START_STICKY
            }
            ACTION_TAP_DICTATE -> {
                fixedNotifOnlyMode = false
                if (ClipboardHelper.canDrawOverlays(this)) {
                    ensureBubbleAttached()
                }
                val delayMs = intent?.getIntExtra(EXTRA_DELAY_MS, 0) ?: 0
                startBubbleDictation(delayMs)
            }
            ACTION_SHOW_AND_LISTEN -> {
                fixedNotifOnlyMode = false
                ensureBubbleAttached()
                startBubbleDictation(0)
            }
            ACTION_SHOW_BUBBLE -> {
                fixedNotifOnlyMode = false
                ensureBubbleAttached()
                promoteForegroundNotification(strings().notifBubbleActive)
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        hideChipRunnable?.let { mainHandler.removeCallbacks(it) }
        removeBubbleViews()
        isBubbleVisibleFlow.value = false
        stateJob?.cancel()
        configJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startBubbleDictation(delayMs: Int) {
        runCatching {
            val current = coordinator.state.value
            if (current is DictationState.Transcribing || current is DictationState.LoadingModel) {
                return
            }
            if (!coordinator.hasRecordAudioPermission()) {
                val permIntent = Intent(this, MainActivity::class.java).apply {
                    action = MainActivity.ACTION_REQUEST_MIC_PERMISSION
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(permIntent)
                showResultChip(strings().bubbleGrantMic)
                return
            }
            promoteForegroundNotification(strings().notifMicReady, withMicrophoneType = true)
            coordinator.toggleDictation(
                source = DictationSource.FLOATING_BUBBLE,
                delayMs = delayMs,
                deliverToClipboard = true
            )
        }.onFailure { err ->
            Log.w("FalaTBubble", "Bubble trigger failure", err)
            val mapped = FriendlyErrorMapper.map(throwable = err, strings = strings())
            if (!mapped.isCancellation) {
                showResultChip(mapped.userMessage)
            }
        }
    }

    private fun observeCoordinatorState() {
        configJob?.cancel()
        configJob = serviceScope.launch {
            coordinator.config.collect { cfg ->
                val nextAccent = AccentPalette.resolveFromConfig(cfg)
                val accentChanged = nextAccent != activeAccent
                activeAccent = nextAccent
                if (accentChanged) {
                    bubbleView?.setAccentColor(nextAccent.primaryArgb)
                    (resultChipView?.background as? GradientDrawable)?.setStroke(
                        dpPx(1).coerceAtLeast(2),
                        nextAccent.primaryArgb
                    )
                    (dismissView?.background as? GradientDrawable)?.setStroke(
                        dpPx(2),
                        nextAccent.primaryArgb
                    )
                }
                if ((accentChanged || lastNotifSubtitle.isNotEmpty()) && (isBubbleVisible || fixedNotifOnlyMode)) {
                    val refreshed = lastNotifSubtitle.ifEmpty {
                        if (isBubbleVisible) strings().notifBubbleReady else strings().notifTapDictate
                    }
                    promoteForegroundNotification(refreshed)
                }
            }
        }

        stateJob?.cancel()
        stateJob = serviceScope.launch {
            coordinator.state.collect { state ->
                val uiStr = strings()
                when (state) {
                    is DictationState.Listening -> {
                        hideResultChipNow()
                        bubbleView?.updateState(BubbleOverlayView.VisualMode.LISTENING, state.level)
                        promoteForegroundNotification(uiStr.imeListening, withMicrophoneType = true)
                    }
                    is DictationState.Transcribing -> {
                        bubbleView?.updateState(BubbleOverlayView.VisualMode.TRANSCRIBING)
                        promoteForegroundNotification(uiStr.transcribing)
                        if (isBubbleVisible || state.source == DictationSource.FLOATING_BUBBLE) {
                            showResultChip(uiStr.transcribing, autoHideMs = 0L)
                        }
                    }
                    is DictationState.LoadingModel -> {
                        bubbleView?.updateState(BubbleOverlayView.VisualMode.TRANSCRIBING)
                        promoteForegroundNotification(state.statusMessage)
                        if (isBubbleVisible) {
                            showResultChip(uiStr.preparing, autoHideMs = 0L)
                        }
                    }
                    is DictationState.Completed -> {
                        bubbleView?.updateState(BubbleOverlayView.VisualMode.IDLE)
                        if (isBubbleVisible || state.source == DictationSource.FLOATING_BUBBLE) {
                            showResultChip(uiStr.bubbleCopiedPrefix + state.text)
                        }
                        promoteForegroundNotification(
                            if (isBubbleVisible) uiStr.notifBubbleReady else uiStr.notifTapDictate
                        )
                    }
                    is DictationState.Failed -> {
                        bubbleView?.updateState(BubbleOverlayView.VisualMode.IDLE)
                        if (isBubbleVisible || state.source == DictationSource.FLOATING_BUBBLE) {
                            showResultChip(state.reason)
                        }
                        promoteForegroundNotification(
                            if (isBubbleVisible) uiStr.notifBubbleReady else uiStr.notifTapDictate
                        )
                    }
                    DictationState.Idle -> {
                        hideResultChipNow()
                        bubbleView?.updateState(BubbleOverlayView.VisualMode.IDLE)
                    }
                }
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun ensureBubbleAttached() {
        if (!ClipboardHelper.canDrawOverlays(this)) return
        if (bubbleView != null) {
            isBubbleVisibleFlow.value = true
            return
        }

        val dm = resources.displayMetrics
        val sizePx = dpPx(70)
        val edgeMargin = dpPx(10)

        val orb = BubbleOverlayView(this).apply {
            setAccentColor(activeAccent.primaryArgb)
        }
        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dm.widthPixels - sizePx - edgeMargin
            y = (dm.heightPixels * 0.42f).toInt()
        }

        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        var startRawX = 0f
        var startRawY = 0f
        var startWinX = 0
        var startWinY = 0
        var dragging = false

        orb.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startRawX = event.rawX
                    startRawY = event.rawY
                    startWinX = params.x
                    startWinY = params.y
                    dragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - startRawX
                    val dy = event.rawY - startRawY
                    if (!dragging && hypot(dx.toDouble(), dy.toDouble()) > touchSlop) {
                        dragging = true
                        showDismissTarget(true)
                    }
                    if (dragging) {
                        params.x = (startWinX + dx.toInt()).coerceIn(-sizePx / 3, dm.widthPixels - (sizePx * 2) / 3)
                        params.y = (startWinY + dy.toInt()).coerceIn(dpPx(24), dm.heightPixels - sizePx - dpPx(16))
                        runCatching { windowManager.updateViewLayout(orb, params) }
                        updateDismissHover(isNearDismissTarget(params, sizePx, dm.widthPixels, dm.heightPixels))
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    val nearClose = dragging && isNearDismissTarget(params, sizePx, dm.widthPixels, dm.heightPixels)
                    showDismissTarget(false)
                    if (nearClose) {
                        coordinator.setBubbleEnabledPreference(false)
                        removeBubbleViews()
                        isBubbleVisibleFlow.value = false
                        if (!coordinator.config.value.fixedNotificationEnabled) {
                            stopForegroundCompat()
                            stopSelf()
                        } else {
                            promoteForegroundNotification(strings().notifTapDictate)
                        }
                    } else if (dragging) {
                        snapBubbleToNearestEdge(orb, params, sizePx, dm.widthPixels, edgeMargin)
                    } else if (abs(event.rawX - startRawX) <= touchSlop) {
                        startBubbleDictation(0)
                    }
                    true
                }
                else -> false
            }
        }

        runCatching {
            windowManager.addView(orb, params)
            bubbleView = orb
            bubbleParams = params
            isBubbleVisibleFlow.value = true
        }
    }

    private fun snapBubbleToNearestEdge(
        orb: View,
        params: WindowManager.LayoutParams,
        sizePx: Int,
        screenWidth: Int,
        edgeMargin: Int
    ) {
        val centerX = params.x + sizePx / 2
        val targetX = if (centerX < screenWidth / 2) edgeMargin else screenWidth - sizePx - edgeMargin
        ValueAnimator.ofInt(params.x, targetX).apply {
            duration = 220L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                params.x = anim.animatedValue as Int
                if (orb.isAttachedToWindow) {
                    runCatching { windowManager.updateViewLayout(orb, params) }
                }
            }
            start()
        }
    }

    private fun isNearDismissTarget(
        params: WindowManager.LayoutParams,
        sizePx: Int,
        screenW: Int,
        screenH: Int
    ): Boolean {
        val bx = params.x + sizePx / 2f
        val by = params.y + sizePx / 2f
        val tx = screenW / 2f
        val ty = screenH - dpPx(64).toFloat()
        return hypot((bx - tx).toDouble(), (by - ty).toDouble()) < dpPx(74)
    }

    private fun showDismissTarget(visible: Boolean) {
        if (!visible) {
            dismissView?.let { v ->
                if (v.isAttachedToWindow) runCatching { windowManager.removeView(v) }
            }
            dismissView = null
            dismissParams = null
            return
        }
        if (dismissView != null) return

        val size = dpPx(56)
        val container = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#E61A1D29"))
                setStroke(dpPx(2), activeAccent.primaryArgb)
            }
            addView(
                TextView(this@OverlayDictationService).apply {
                    text = "X"
                    setTextColor(Color.WHITE)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
                    gravity = Gravity.CENTER
                },
                FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            )
        }
        val params = WindowManager.LayoutParams(
            size,
            size,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dpPx(36)
        }
        runCatching {
            windowManager.addView(container, params)
            dismissView = container
            dismissParams = params
        }
    }

    private fun updateDismissHover(hovered: Boolean) {
        val bg = dismissView?.background as? GradientDrawable ?: return
        bg.setColor(
            if (hovered) activeAccent.primaryArgb else Color.parseColor("#E61A1D29")
        )
        (dismissView?.getChildAt(0) as? TextView)?.setTextColor(
            if (hovered) activeAccent.onPrimaryArgb else Color.WHITE
        )
    }

    private fun showResultChip(message: String, autoHideMs: Long = 3200L) {
        if (!ClipboardHelper.canDrawOverlays(this)) return
        hideChipRunnable?.let { mainHandler.removeCallbacks(it) }
        resultChipView?.let { existing ->
            if (existing.isAttachedToWindow) runCatching { windowManager.removeView(existing) }
        }

        val dm = resources.displayMetrics
        val bp = bubbleParams
        val onRight = bp == null || (bp.x + dpPx(35)) >= dm.widthPixels / 2

        val chip = TextView(this).apply {
            text = message
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(dpPx(14), dpPx(9), dpPx(14), dpPx(9))
            maxWidth = (dm.widthPixels * 0.62f).toInt()
            background = GradientDrawable().apply {
                cornerRadius = dpPx(18).toFloat()
                setColor(Color.parseColor("#F512141D"))
                setStroke(dpPx(1).coerceAtLeast(2), activeAccent.primaryArgb)
            }
            setOnClickListener {
                hideResultChipNow()
            }
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = if (onRight) Gravity.TOP or Gravity.END else Gravity.TOP or Gravity.START
            x = if (bp != null) dpPx(88) else dpPx(18)
            y = bp?.y ?: dpPx(140)
        }

        runCatching {
            windowManager.addView(chip, params)
            resultChipView = chip
            resultChipParams = params
            if (autoHideMs > 0L) {
                val hideTask = Runnable { hideResultChipNow() }
                hideChipRunnable = hideTask
                mainHandler.postDelayed(hideTask, autoHideMs)
            }
        }
    }

    private fun hideResultChipNow() {
        resultChipView?.let { v ->
            if (v.isAttachedToWindow) runCatching { windowManager.removeView(v) }
        }
        resultChipView = null
        resultChipParams = null
    }

    private fun removeBubbleViews() {
        showDismissTarget(false)
        hideResultChipNow()
        bubbleView?.let { v ->
            if (v.isAttachedToWindow) runCatching { windowManager.removeView(v) }
        }
        bubbleView = null
        bubbleParams = null
    }

    private fun promoteForegroundNotification(subtitle: String, withMicrophoneType: Boolean = false) {
        lastNotifSubtitle = subtitle
        val notif = buildNotification(subtitle)
        val hasMicPerm = coordinator.hasRecordAudioPermission()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && !hasMicPerm) {
            // Android 14+ enforces RECORD_AUDIO whenever foregroundServiceType=microphone is declared
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIF_ID, notif)
            return
        }
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && (withMicrophoneType || Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE)) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(this, NOTIF_ID, notif, type)
        }.onFailure {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIF_ID, notif)
        }
    }

    private fun stopForegroundCompat() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    }

    private fun buildNotification(subtitle: String): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val openPi = PendingIntentCompat.getActivity(
            this, 101, openAppIntent, PendingIntent.FLAG_UPDATE_CURRENT, false
        )

        val dictateIntent = Intent(this, OverlayDictationService::class.java).apply {
            action = ACTION_TAP_DICTATE
            putExtra(EXTRA_DELAY_MS, coordinator.config.value.fixedNotificationDelayMs)
        }
        val dictatePi = PendingIntentCompat.getService(
            this, 102, dictateIntent, PendingIntent.FLAG_UPDATE_CURRENT, false
        )

        val closeIntent = Intent(this, OverlayDictationService::class.java).apply {
            action = ACTION_HIDE_ALL
        }
        val closePi = PendingIntentCompat.getService(
            this, 103, closeIntent, PendingIntent.FLAG_UPDATE_CURRENT, false
        )

        val uiStr = strings()
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_mic)
            .setColor(activeAccent.primaryArgb)
            .setContentTitle(uiStr.notifTitle)
            .setContentText(subtitle)
            .setContentIntent(openPi)
            .setOngoing(true)
            .setSilent(true)
            .addAction(R.drawable.ic_tile_mic, uiStr.notifActionDictate, dictatePi)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, uiStr.notifActionClose, closePi)
            .build()
    }

    private fun createNotificationChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val ch = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notif_channel_dictation),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notif_channel_dictation_desc)
            setShowBadge(false)
        }
        nm.createNotificationChannel(ch)
    }

    private fun overlayWindowType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun dpPx(dp: Int): Int = (dp * resources.displayMetrics.density).toInt()

    companion object {
        private const val CHANNEL_ID = "falat_dictation"
        private const val NOTIF_ID = 7102

        const val ACTION_SHOW_BUBBLE = "com.edvan.falat.action.SHOW_BUBBLE"
        const val ACTION_HIDE_BUBBLE = "com.edvan.falat.action.HIDE_BUBBLE"
        const val ACTION_SHOW_AND_LISTEN = "com.edvan.falat.action.SHOW_AND_LISTEN"
        const val ACTION_TAP_DICTATE = "com.edvan.falat.action.TAP_DICTATE"
        const val ACTION_SHOW_FIXED_NOTIFICATION = "com.edvan.falat.action.SHOW_FIXED_NOTIF"
        const val ACTION_HIDE_ALL = "com.edvan.falat.action.HIDE_ALL"
        const val EXTRA_DELAY_MS = "extra_delay_ms"

        val isBubbleVisibleFlow = kotlinx.coroutines.flow.MutableStateFlow(false)

        val isBubbleVisible: Boolean
            get() = isBubbleVisibleFlow.value

        fun showBubble(context: Context) = startServiceAction(context, ACTION_SHOW_BUBBLE)
        fun hideBubble(context: Context) = startServiceAction(context, ACTION_HIDE_BUBBLE)
        fun showBubbleAndListen(context: Context) = startServiceAction(context, ACTION_SHOW_AND_LISTEN)
        fun triggerTapDictation(context: Context) = startServiceAction(context, ACTION_TAP_DICTATE)
        fun showFixedNotification(context: Context) = startServiceAction(context, ACTION_SHOW_FIXED_NOTIFICATION)
        fun hideAll(context: Context) = startServiceAction(context, ACTION_HIDE_ALL)

        private fun startServiceAction(context: Context, action: String) {
            val intent = Intent(context, OverlayDictationService::class.java).apply {
                this.action = action
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
