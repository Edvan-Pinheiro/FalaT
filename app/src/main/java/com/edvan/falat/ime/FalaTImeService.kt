package com.edvan.falat.ime

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.text.TextUtils
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.VisibleForTesting
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.edvan.falat.FalaTApp
import com.edvan.falat.MainActivity
import com.edvan.falat.R
import com.edvan.falat.data.AppStrings
import com.edvan.falat.data.DictationSource
import com.edvan.falat.data.DictationState
import com.edvan.falat.data.FriendlyErrorMapper
import com.edvan.falat.data.SpeechConfig
import com.edvan.falat.data.SupportedLanguage
import com.edvan.falat.engine.DictationCoordinator
import com.edvan.falat.system.MemoryHealthLevel
import com.edvan.falat.system.ProcessMemoryReader
import com.edvan.falat.system.ProcessMemorySnapshot
import com.edvan.falat.system.RamBadgeEvaluation
import com.edvan.falat.system.RamHealthClassifier
import com.edvan.falat.ui.theme.AccentColorPalette
import com.edvan.falat.ui.theme.AccentPalette
import com.edvan.falat.ui.theme.AccentPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Offline Voice Keyboard (IME) with fixed height, inline quick language selector, 60fps VoiceWaveView, and locked spinner. */
class FalaTImeService : InputMethodService() {

    private val imeScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var coordinator: DictationCoordinator
    private val holdRepeatHandler = HoldToRepeatHandler()
    private var uiJob: Job? = null
    private var configJob: Job? = null
    private var ramModelJob: Job? = null
    private var ramPollingJob: Job? = null
    private var isInputVisible: Boolean = false

    internal var contentShell: LinearLayout? = null
    internal var topBarView: LinearLayout? = null
    internal var logoView: ImageView? = null
    internal var settingsButton: ImageView? = null
    internal var langChip: TextView? = null
    internal var switchKeyboardButton: ImageView? = null
    internal var centerStageContainer: FrameLayout? = null
    internal var centerCardView: FrameLayout? = null
    internal var ramBadgeContainer: LinearLayout? = null
    internal var ramDotView: View? = null
    internal var ramBadgeLabel: TextView? = null
    internal var languagePickerPanel: LinearLayout? = null
    internal var languageScrollView: ScrollView? = null
    internal var languagePickerList: LinearLayout? = null
    internal var statusLabel: TextView? = null
    internal var voiceWaveView: VoiceWaveView? = null
    internal var micActionContainer: LinearLayout? = null
    internal var micSpinner: ProgressBar? = null
    internal var micButtonLabel: TextView? = null
    internal var backspaceKey: FrameLayout? = null
    internal var spaceKey: TextView? = null
    internal var enterKey: FrameLayout? = null

    private var backspaceIcon: ImageView? = null
    private var enterIcon: ImageView? = null
    private val ramBadgeBg = GradientDrawable()
    private val ramDotBg = GradientDrawable().apply { shape = GradientDrawable.OVAL }
    private var lastRenderedRamMb: Int = Int.MIN_VALUE
    private var lastRenderedRamLevel: MemoryHealthLevel? = null
    internal var activeAccent: AccentColorPalette = AccentPalette.paletteFor(AccentPreset.ROSE.argb)
        private set

    internal val isRamPollingActive: Boolean
        get() = ramPollingJob?.isActive == true

    internal var isLanguagePickerVisible: Boolean = false
        private set
    private val languageRowHolders = ArrayList<LanguageRowHolder>()
    private var currentStrings: AppStrings = AppStrings.forLocale(com.edvan.falat.data.ResolvedUiLocale.PT_BR)

    private data class LanguageRowHolder(
        val language: SupportedLanguage,
        val container: LinearLayout,
        val badgeView: TextView,
        val nameView: TextView,
        val checkView: TextView
    )

    override fun onCreate() {
        super.onCreate()
        coordinator = (applicationContext as FalaTApp).coordinator
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreateInputView(): View {
        languageRowHolders.clear()
        isLanguagePickerVisible = false
        val initialCfg = coordinator.config.value
        activeAccent = AccentPalette.resolveFromConfig(initialCfg)
        currentStrings = AppStrings.forContext(this, initialCfg.appLanguage)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0B0C11"))
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val navBars = insets.getInsets(
                WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPadding(0, 0, 0, navBars.bottom)
            insets
        }

        // Fixed height shell keeps WhatsApp and host apps completely steady across every dictation phase
        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        contentShell = shell
        root.addView(
            shell,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(FIXED_KEYBOARD_HEIGHT_DP)
            )
        )

        // Minimal header: Icon + "FalaT" | Settings Gear | Language Tag | Switch Keyboard
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topBarView = topBar

        val logo = ImageView(this).apply {
            setImageDrawable(AccentPalette.createTwoLayerMarkDrawable(this@FalaTImeService, activeAccent.primaryArgb))
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "FalaT"
        }
        logoView = logo
        topBar.addView(logo, LinearLayout.LayoutParams(dp(22), dp(22)))

        val title = TextView(this).apply {
            text = "FalaT"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(8)
            }
        }
        topBar.addView(title)

        val gearBtn = ImageView(this).apply {
            setImageResource(R.drawable.ic_settings)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(7), dp(7), dp(7), dp(7))
            contentDescription = currentStrings.navSettings
            background = GradientDrawable().apply {
                cornerRadius = dp(11).toFloat()
                setColor(Color.parseColor("#1A1D29"))
            }
            setOnClickListener { openFalaTSettings() }
        }
        settingsButton = gearBtn
        topBar.addView(
            gearBtn,
            LinearLayout.LayoutParams(dp(34), dp(32))
        )

        val langView = TextView(this).apply {
            text = SupportedLanguage.fromCode(coordinator.config.value.languageCode).shortTag
            setTextColor(activeAccent.primaryArgb)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(5), dp(10), dp(5))
            background = GradientDrawable().apply {
                cornerRadius = dp(11).toFloat()
                setColor(Color.parseColor("#1A1D29"))
                setStroke(1, activeAccent.primaryArgb)
            }
            setOnClickListener { toggleLanguagePicker() }
        }
        langChip = langView
        topBar.addView(
            langView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(32)
            ).apply { marginStart = dp(8) }
        )

        val switchBtn = ImageView(this).apply {
            setImageResource(R.drawable.ic_keyboard)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(7), dp(7), dp(7), dp(7))
            contentDescription = currentStrings.imeKeyboardSwitch
            background = GradientDrawable().apply {
                cornerRadius = dp(11).toFloat()
                setColor(Color.parseColor("#1A1D29"))
            }
            setOnClickListener { switchKeyboardPicker() }
        }
        switchKeyboardButton = switchBtn
        topBar.addView(
            switchBtn,
            LinearLayout.LayoutParams(dp(34), dp(32)).apply { marginStart = dp(8) }
        )

        shell.addView(
            topBar,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(38))
        )

        // Fixed-bounds center stage swapping between Voice Dictation Card and Inline Language Selector without changing 282dp height
        val centerStage = FrameLayout(this)
        centerStageContainer = centerStage

        // View A: Voice Dictation Card (FrameLayout keeps status centered and pins subtle live RAM pill top-right)
        val centerCard = FrameLayout(this).apply {
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = GradientDrawable().apply {
                cornerRadius = dp(20).toFloat()
                setColor(Color.parseColor("#12141D"))
                setStroke(dp(1).coerceAtLeast(2), Color.parseColor("#262A3E"))
            }
        }
        centerCardView = centerCard

        val centerContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }

        val status = TextView(this).apply {
            text = currentStrings.imeTapToSpeakHint
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        statusLabel = status
        centerContent.addView(
            status,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(22)).apply {
                marginStart = dp(72)
                marginEnd = dp(72)
            }
        )

        // Organic 60fps canvas waveform inside fixed 38dp row
        val waveView = VoiceWaveView(this).apply {
            setAccentColor(activeAccent.primaryArgb)
        }
        voiceWaveView = waveView
        centerContent.addView(
            waveView,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(38)).apply {
                topMargin = dp(8)
                bottomMargin = dp(10)
            }
        )

        // Primary dictation button container with built-in rotating spinner for locked processing state
        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(20), 0, dp(20), 0)
            background = GradientDrawable().apply {
                cornerRadius = dp(25).toFloat()
                setColor(activeAccent.primaryArgb)
            }
            setOnClickListener { handleImeMicTap() }
        }
        micActionContainer = actionRow

        val spinner = ProgressBar(this, null, android.R.attr.progressBarStyleSmall).apply {
            isIndeterminate = true
            indeterminateTintList = ColorStateList.valueOf(activeAccent.onPrimaryArgb)
            visibility = View.GONE
        }
        micSpinner = spinner
        actionRow.addView(
            spinner,
            LinearLayout.LayoutParams(dp(20), dp(20)).apply { marginEnd = dp(10) }
        )

        val micLabel = TextView(this).apply {
            text = currentStrings.imeTapToSpeakCta
            setTextColor(activeAccent.onPrimaryArgb)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            maxLines = 1
        }
        micButtonLabel = micLabel
        actionRow.addView(
            micLabel,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        centerContent.addView(
            actionRow,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(50))
        )

        centerCard.addView(
            centerContent,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        val ramBadge = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(7), 0, dp(7), 0)
            ramBadgeBg.cornerRadius = dp(10).toFloat()
            background = ramBadgeBg
        }
        ramBadgeContainer = ramBadge

        val ramDot = View(this).apply {
            background = ramDotBg
        }
        ramDotView = ramDot
        ramBadge.addView(
            ramDot,
            LinearLayout.LayoutParams(dp(6), dp(6)).apply {
                marginEnd = dp(4)
            }
        )

        val ramText = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.MONOSPACE
            fontFeatureSettings = "tnum"
            includeFontPadding = false
            maxLines = 1
            gravity = Gravity.CENTER
        }
        ramBadgeLabel = ramText
        ramBadge.addView(
            ramText,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        centerCard.addView(
            ramBadge,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                dp(19),
                Gravity.TOP or Gravity.END
            )
        )
        lastRenderedRamMb = Int.MIN_VALUE
        lastRenderedRamLevel = null
        applyRamEvaluation(RamHealthClassifier.classify(ProcessMemorySnapshot(0, 0), null))

        centerStage.addView(
            centerCard,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        // View B: Inline Scrollable Quick Language Selector (replaces center card in-place, zero height jump)
        val langPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = GradientDrawable().apply {
                cornerRadius = dp(20).toFloat()
                setColor(Color.parseColor("#12141D"))
                setStroke(dp(1).coerceAtLeast(2), Color.parseColor("#262A3E"))
            }
        }
        languagePickerPanel = langPanel

        val scrollView = ScrollView(this).apply {
            isVerticalScrollBarEnabled = true
            isScrollbarFadingEnabled = false
            isVerticalFadingEdgeEnabled = true
            setFadingEdgeLength(dp(10))
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        }
        languageScrollView = scrollView

        val listContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2), dp(2), dp(2), dp(2))
        }
        languagePickerList = listContainer

        SupportedLanguage.entries.forEach { lang ->
            val holder = createLanguageRow(lang)
            languageRowHolders.add(holder)
            listContainer.addView(
                holder.container,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(40)).apply {
                    bottomMargin = dp(5)
                }
            )
        }
        scrollView.addView(
            listContainer,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )
        langPanel.addView(
            scrollView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        )

        centerStage.addView(
            langPanel,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        updateLanguagePickerSelection(coordinator.config.value.languageCode)

        shell.addView(
            centerStage,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply {
                topMargin = dp(10)
                bottomMargin = dp(10)
            }
        )

        // Bottom cursor utility bar: Vector Backspace | Localized Space | Vector Enter
        val utilityRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val bsIcon = ImageView(this@FalaTImeService).apply {
            setImageResource(R.drawable.ic_backspace)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            contentDescription = currentStrings.imeDeleteDesc
        }
        backspaceIcon = bsIcon

        val bsContainer = FrameLayout(this).apply {
            contentDescription = currentStrings.imeDeleteDesc
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.parseColor("#1A1D29"))
            }
            addView(
                bsIcon,
                FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER)
            )
            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        (v.background as? GradientDrawable)?.setColor(Color.parseColor("#2A2E42"))
                        holdRepeatHandler.start(imeScope) { step ->
                            deleteCharOrSelection()
                            if (step == 0 || step % 2 == 0) {
                                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            }
                        }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        (v.background as? GradientDrawable)?.setColor(Color.parseColor("#1A1D29"))
                        holdRepeatHandler.stop()
                        true
                    }
                    else -> false
                }
            }
        }
        backspaceKey = bsContainer
        utilityRow.addView(
            bsContainer,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
        )

        val spaceBtn = makeUtilityKey(
            spaceLabelFor(coordinator.config.value.languageCode, currentStrings.locale.langTag)
        ) {
            currentInputConnection?.commitText(" ", 1)
        }
        spaceKey = spaceBtn
        utilityRow.addView(
            spaceBtn,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.4f).apply {
                marginStart = dp(8)
                marginEnd = dp(8)
            }
        )

        val entIcon = ImageView(this@FalaTImeService).apply {
            setImageResource(R.drawable.ic_enter)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            contentDescription = currentStrings.imeEnterDesc
        }
        enterIcon = entIcon

        val enterBtn = FrameLayout(this).apply {
            contentDescription = currentStrings.imeEnterDesc
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.parseColor("#1A1D29"))
            }
            addView(
                entIcon,
                FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER)
            )
            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        (v.background as? GradientDrawable)?.setColor(Color.parseColor("#2A2E42"))
                        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        (v.background as? GradientDrawable)?.setColor(Color.parseColor("#1A1D29"))
                        sendEnterKey()
                        true
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        (v.background as? GradientDrawable)?.setColor(Color.parseColor("#1A1D29"))
                        true
                    }
                    else -> false
                }
            }
            setOnClickListener { sendEnterKey() }
        }
        enterKey = enterBtn
        utilityRow.addView(
            enterBtn,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
        )

        shell.addView(
            utilityRow,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48))
        )

        bindCoordinatorUpdates()
        return root
    }

    override fun onStartInputView(attribute: android.view.inputmethod.EditorInfo?, restarting: Boolean) {
        super.onStartInputView(attribute, restarting)
        isInputVisible = true
        setLanguagePickerVisible(false)
        val cfg = coordinator.config.value
        syncLanguageUi(cfg.languageCode, cfg.appLanguage)
        startRamPolling()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        isInputVisible = false
        stopRamPolling()
        holdRepeatHandler.stop()
        voiceWaveView?.stop()
        setLanguagePickerVisible(false)
        super.onFinishInputView(finishingInput)
    }

    override fun onEvaluateInputViewShown(): Boolean {
        super.onEvaluateInputViewShown()
        // Dedicated voice keyboard remains accessible even when a physical/emulator keyboard is present
        return true
    }

    override fun onDestroy() {
        isInputVisible = false
        stopRamPolling()
        holdRepeatHandler.stop()
        voiceWaveView?.stop()
        uiJob?.cancel()
        configJob?.cancel()
        ramModelJob?.cancel()
        imeScope.cancel()
        super.onDestroy()
    }

    internal fun deleteCharOrSelection() {
        val ic = currentInputConnection ?: return
        val selected = runCatching { ic.getSelectedText(0) }.getOrNull()
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            ic.deleteSurroundingText(1, 0)
        }
    }

    internal fun sendEnterKey() {
        val ic = currentInputConnection ?: return
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
    }

    private fun openFalaTSettings() {
        val intent = Intent(this, MainActivity::class.java).apply {
            action = MainActivity.ACTION_OPEN_SETTINGS
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        }
        startActivity(intent)
    }

    private fun handleImeMicTap() {
        runCatching {
            val cur = coordinator.state.value
            if (cur is DictationState.Transcribing || cur is DictationState.LoadingModel) {
                return
            }
            if (!coordinator.hasRecordAudioPermission()) {
                val intent = Intent(this, MainActivity::class.java).apply {
                    action = MainActivity.ACTION_REQUEST_MIC_PERMISSION
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
                return
            }
            coordinator.toggleDictation(
                source = DictationSource.VOICE_KEYBOARD,
                delayMs = 0,
                deliverToClipboard = false,
                onTranscriptReady = { dictated ->
                    val textWithSpace = if (dictated.endsWith(" ")) dictated else "$dictated "
                    currentInputConnection?.commitText(textWithSpace, 1)
                }
            )
        }.onFailure { err ->
            Log.w("FalaTImeService", "IME dictation trigger failed", err)
            val mapped = FriendlyErrorMapper.map(throwable = err, strings = currentStrings)
            if (!mapped.isCancellation) {
                statusLabel?.text = mapped.userMessage
                statusLabel?.setTextColor(Color.parseColor("#F59E0B"))
                statusLabel?.visibility = View.VISIBLE
            }
        }
    }

    internal fun toggleLanguagePicker() {
        setLanguagePickerVisible(!isLanguagePickerVisible)
    }

    internal fun setLanguagePickerVisible(visible: Boolean) {
        isLanguagePickerVisible = visible
        centerCardView?.visibility = if (visible) View.GONE else View.VISIBLE
        languagePickerPanel?.visibility = if (visible) View.VISIBLE else View.GONE
        updateLangChipStyle()
        if (visible) {
            val activeCode = coordinator.config.value.languageCode
            updateLanguagePickerSelection(activeCode)
            languageScrollView?.post {
                val activeRow = languageRowHolders.firstOrNull {
                    it.language.code.equals(activeCode, ignoreCase = true)
                }?.container
                if (activeRow != null) {
                    val targetY = if (activeRow.top < dp(65)) 0 else (activeRow.top - dp(44)).coerceAtLeast(0)
                    languageScrollView?.scrollTo(0, targetY)
                }
            }
        }
    }

    private fun createLanguageRow(lang: SupportedLanguage): LanguageRowHolder {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            isFocusable = true
            setPadding(dp(10), 0, dp(10), 0)
            setOnClickListener { selectLanguageInline(lang) }
        }

        val badge = TextView(this).apply {
            text = lang.shortTag
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            maxLines = 1
        }
        row.addView(badge, LinearLayout.LayoutParams(dp(54), dp(24)))

        val name = TextView(this).apply {
            text = lang.displayName(currentStrings.locale)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        row.addView(
            name,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(10)
                marginEnd = dp(8)
            }
        )

        val check = TextView(this).apply {
            text = "✓"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(activeAccent.primaryArgb)
            gravity = Gravity.CENTER
        }
        row.addView(check, LinearLayout.LayoutParams(dp(20), LinearLayout.LayoutParams.WRAP_CONTENT))

        return LanguageRowHolder(
            language = lang,
            container = row,
            badgeView = badge,
            nameView = name,
            checkView = check
        )
    }

    private fun selectLanguageInline(lang: SupportedLanguage) {
        coordinator.updateLanguage(lang.code)
        syncLanguageUi(lang.code, coordinator.config.value.appLanguage)
        setLanguagePickerVisible(false)
    }

    private fun updateLangChipStyle() {
        val chip = langChip ?: return
        chip.setTextColor(activeAccent.primaryArgb)
        val bg = (chip.background as? GradientDrawable) ?: GradientDrawable().also { chip.background = it }
        bg.cornerRadius = dp(11).toFloat()
        bg.setColor(
            if (isLanguagePickerVisible) {
                AccentPalette.withAlpha(activeAccent.primaryArgb, 0x28)
            } else {
                Color.parseColor("#1A1D29")
            }
        )
        bg.setStroke(dp(1).coerceAtLeast(1), activeAccent.primaryArgb)
    }

    private fun applyAccentTheme(cfg: SpeechConfig) {
        val next = AccentPalette.resolveFromConfig(cfg)
        activeAccent = next
        logoView?.setImageDrawable(AccentPalette.createTwoLayerMarkDrawable(this, next.primaryArgb))
        voiceWaveView?.setAccentColor(next.primaryArgb)
        updateLangChipStyle()
    }

    private fun syncLanguageUi(
        languageCode: String,
        appLanguageCode: String = coordinator.config.value.appLanguage
    ) {
        currentStrings = AppStrings.forContext(this, appLanguageCode)
        val activeLang = SupportedLanguage.fromCode(languageCode)
        langChip?.text = activeLang.shortTag
        settingsButton?.contentDescription = currentStrings.navSettings
        switchKeyboardButton?.contentDescription = currentStrings.imeKeyboardSwitch
        backspaceKey?.contentDescription = currentStrings.imeDeleteDesc
        backspaceIcon?.contentDescription = currentStrings.imeDeleteDesc
        enterKey?.contentDescription = currentStrings.imeEnterDesc
        enterIcon?.contentDescription = currentStrings.imeEnterDesc
        ramBadgeLabel?.text?.takeIf { it.isNotEmpty() }?.let { ramTxt ->
            ramBadgeContainer?.contentDescription = "${currentStrings.imeRamUsageDesc}: $ramTxt"
        }
        spaceKey?.text = spaceLabelFor(activeLang.code, currentStrings.locale.langTag)
        updateLanguagePickerSelection(activeLang.code)
        renderDictationState(coordinator.state.value)
    }

    private fun updateLanguagePickerSelection(languageCode: String) {
        val activeLang = SupportedLanguage.fromCode(languageCode)
        val primaryArgb = activeAccent.primaryArgb
        val onPrimaryArgb = activeAccent.onPrimaryArgb
        val selectedSurface = AccentPalette.withAlpha(primaryArgb, 0x24)
        languageRowHolders.forEach { holder ->
            val selected = holder.language == activeLang
            holder.nameView.text = holder.language.displayName(currentStrings.locale)
            holder.container.background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(if (selected) selectedSurface else Color.parseColor("#181B27"))
                setStroke(
                    dp(1).coerceAtLeast(1),
                    if (selected) primaryArgb else Color.parseColor("#23273A")
                )
            }
            holder.badgeView.background = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(if (selected) primaryArgb else Color.parseColor("#23273B"))
            }
            holder.badgeView.setTextColor(
                if (selected) onPrimaryArgb else primaryArgb
            )
            holder.nameView.setTextColor(
                if (selected) primaryArgb else Color.parseColor("#E2E8F0")
            )
            holder.nameView.typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            holder.checkView.setTextColor(primaryArgb)
            holder.checkView.visibility = if (selected) View.VISIBLE else View.INVISIBLE
        }
    }

    private fun bindCoordinatorUpdates() {
        configJob?.cancel()
        configJob = imeScope.launch {
            coordinator.config.collect { cfg ->
                applyAccentTheme(cfg)
                syncLanguageUi(cfg.languageCode, cfg.appLanguage)
            }
        }

        uiJob?.cancel()
        uiJob = imeScope.launch {
            coordinator.state.collect { state ->
                renderDictationState(state)
            }
        }

        ramModelJob?.cancel()
        ramModelJob = imeScope.launch {
            coordinator.isModelLoaded.collect {
                if (isInputVisible) {
                    refreshRamBadgeOnce()
                }
            }
        }
    }

    private fun startRamPolling() {
        ramPollingJob?.cancel()
        ramPollingJob = imeScope.launch {
            while (isActive && isInputVisible) {
                refreshRamBadgeOnce()
                delay(RAM_POLL_INTERVAL_MS)
            }
        }
    }

    private fun stopRamPolling() {
        ramPollingJob?.cancel()
        ramPollingJob = null
    }

    private suspend fun refreshRamBadgeOnce() {
        val evaluation = runCatching {
            ProcessMemoryReader.readTelemetry(applicationContext)
        }.getOrNull() ?: return
        applyRamEvaluation(evaluation)
    }

    @VisibleForTesting
    internal fun applyRamEvaluation(evaluation: RamBadgeEvaluation) {
        val container = ramBadgeContainer ?: return
        val label = ramBadgeLabel ?: return
        val levelChanged = evaluation.level != lastRenderedRamLevel
        val valueChanged = evaluation.processMb != lastRenderedRamMb
        if (!levelChanged && !valueChanged) return

        if (levelChanged) {
            lastRenderedRamLevel = evaluation.level
            ramDotBg.setColor(Color.parseColor(evaluation.level.dotColorHex))
            ramBadgeBg.setColor(Color.parseColor(evaluation.level.backgroundColorHex))
            ramBadgeBg.setStroke(
                dp(1).coerceAtLeast(1),
                Color.parseColor(evaluation.level.borderColorHex)
            )
            label.setTextColor(Color.parseColor(evaluation.level.textColorHex))
        }

        if (valueChanged) {
            lastRenderedRamMb = evaluation.processMb
            val text = evaluation.labelText
            label.text = text
            container.contentDescription = "${currentStrings.imeRamUsageDesc}: $text"
        }
    }

    private fun renderDictationState(state: DictationState) {
        val idleFill = activeAccent.primaryArgb
        val idleContent = activeAccent.onPrimaryArgb
        val listeningFill = activeAccent.primaryDarkArgb
        val listeningContent = AccentPalette.onPrimaryArgb(listeningFill)
        val busyFill = AccentPalette.darkenArgb(activeAccent.primaryArgb, 0.50f)
        val busyContent = AccentPalette.onPrimaryArgb(busyFill)

        when (state) {
            DictationState.Idle -> {
                statusLabel?.text = currentStrings.imeTapToSpeakHint
                statusLabel?.setTextColor(Color.parseColor("#94A3B8"))
                statusLabel?.visibility = View.VISIBLE
                applyActionButtonState(
                    label = currentStrings.imeTapToSpeakCta,
                    fillArgb = idleFill,
                    contentArgb = idleContent,
                    locked = false
                )
                voiceWaveView?.updateState(listening = false, busy = false, level = 0f)
            }
            is DictationState.LoadingModel -> {
                statusLabel?.text = currentStrings.preparing
                statusLabel?.setTextColor(Color.parseColor("#CBD5E1"))
                statusLabel?.visibility = View.VISIBLE
                applyActionButtonState(
                    label = currentStrings.preparing,
                    fillArgb = busyFill,
                    contentArgb = busyContent,
                    locked = true
                )
                voiceWaveView?.updateState(listening = false, busy = true, level = 0f)
            }
            is DictationState.Listening -> {
                if (isLanguagePickerVisible) {
                    setLanguagePickerVisible(false)
                }
                statusLabel?.text = currentStrings.imeListening
                statusLabel?.setTextColor(Color.WHITE)
                statusLabel?.visibility = View.VISIBLE
                applyActionButtonState(
                    label = currentStrings.imeStopTranscribeCta,
                    fillArgb = listeningFill,
                    contentArgb = listeningContent,
                    locked = false
                )
                voiceWaveView?.updateState(listening = true, busy = false, level = state.level)
            }
            is DictationState.Transcribing -> {
                statusLabel?.text = ""
                statusLabel?.visibility = View.INVISIBLE
                applyActionButtonState(
                    label = currentStrings.transcribing,
                    fillArgb = busyFill,
                    contentArgb = busyContent,
                    locked = true
                )
                voiceWaveView?.updateState(listening = false, busy = true, level = 0f)
            }
            is DictationState.Completed -> {
                if (state.source == DictationSource.VOICE_KEYBOARD) {
                    statusLabel?.text = currentStrings.imeTextInserted
                    statusLabel?.setTextColor(Color.parseColor("#10B981"))
                } else {
                    statusLabel?.text = currentStrings.imeTapToSpeakHint
                    statusLabel?.setTextColor(Color.parseColor("#94A3B8"))
                }
                statusLabel?.visibility = View.VISIBLE
                applyActionButtonState(
                    label = currentStrings.imeTapToSpeakCta,
                    fillArgb = idleFill,
                    contentArgb = idleContent,
                    locked = false
                )
                voiceWaveView?.updateState(listening = false, busy = false, level = 0f)
            }
            is DictationState.Failed -> {
                statusLabel?.text = state.reason
                statusLabel?.setTextColor(Color.parseColor("#F59E0B"))
                statusLabel?.visibility = View.VISIBLE
                applyActionButtonState(
                    label = currentStrings.imeTapToSpeakCta,
                    fillArgb = idleFill,
                    contentArgb = idleContent,
                    locked = false
                )
                voiceWaveView?.updateState(listening = false, busy = false, level = 0f)
            }
        }
    }

    private fun applyActionButtonState(label: String, fillArgb: Int, contentArgb: Int, locked: Boolean) {
        micButtonLabel?.text = label
        micButtonLabel?.setTextColor(contentArgb)
        micSpinner?.indeterminateTintList = ColorStateList.valueOf(contentArgb)
        micSpinner?.visibility = if (locked) View.VISIBLE else View.GONE
        micActionContainer?.apply {
            isEnabled = !locked
            isClickable = !locked
            alpha = if (locked) 0.88f else 1.0f
            (background as? GradientDrawable)?.setColor(fillArgb)
        }
    }

    private fun switchKeyboardPicker() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.P || !switchToPreviousInputMethod()) {
            imm.showInputMethodPicker()
        }
    }

    private fun makeUtilityKey(label: String, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            setTextColor(Color.parseColor("#E2E8F0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.parseColor("#1A1D29"))
            }
            setOnClickListener { onClick() }
        }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    companion object {
        const val FIXED_KEYBOARD_HEIGHT_DP = 282
        private const val RAM_POLL_INTERVAL_MS = 650L

        internal fun spaceLabelFor(languageCode: String, systemLocaleLang: String? = null): String {
            val effective = if (languageCode == SupportedLanguage.AUTO.code) {
                systemLocaleLang?.lowercase() ?: SupportedLanguage.PORTUGUESE.code
            } else {
                languageCode.lowercase()
            }
            return when (effective) {
                "pt" -> "Espaço"
                "es" -> "Espacio"
                "fr" -> "Espace"
                "de" -> "Leerzeichen"
                "it" -> "Spazio"
                "nl" -> "Spatie"
                "pl" -> "Spacja"
                "el" -> "Κενό"
                "zh" -> "空格"
                "ja" -> "スペース"
                "ko" -> "스페이스"
                "vi" -> "Cách"
                "ar" -> "مسافة"
                "en" -> "Space"
                else -> "Espaço"
            }
        }
    }
}
