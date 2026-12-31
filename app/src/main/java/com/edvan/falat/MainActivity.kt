package com.edvan.falat

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.edvan.falat.data.AppStrings
import com.edvan.falat.data.DictationSource
import com.edvan.falat.data.DictationState
import com.edvan.falat.ime.FalaTImeService
import com.edvan.falat.service.OverlayDictationService
import com.edvan.falat.system.ClipboardHelper
import com.edvan.falat.ui.screens.HistoryScreen
import com.edvan.falat.ui.screens.HomeScreen
import com.edvan.falat.ui.screens.SettingsScreen
import com.edvan.falat.ui.theme.AccentPalette
import com.edvan.falat.ui.theme.FalaTAccent
import com.edvan.falat.ui.theme.FalaTColors
import com.edvan.falat.ui.theme.FalaTTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** Single-activity Compose shell handling dictation, shared audio intents, and permission flows. */
class MainActivity : ComponentActivity() {

    private var pendingDictateAfterMicPerm = false
    private var pendingBubbleAfterMicPerm = false
    private val requestedTabFlow = MutableStateFlow<Int?>(null)

    private val micPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val coordinator = (application as FalaTApp).coordinator
            if (granted) {
                when {
                    pendingBubbleAfterMicPerm -> {
                        pendingBubbleAfterMicPerm = false
                        startBubbleSafely()
                    }
                    pendingDictateAfterMicPerm -> {
                        pendingDictateAfterMicPerm = false
                        coordinator.toggleDictation(DictationSource.MICROPHONE)
                    }
                }
            } else {
                pendingBubbleAfterMicPerm = false
                pendingDictateAfterMicPerm = false
            }
        }

    private val notifPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(FalaTColors.BgObsidian.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(FalaTColors.BgObsidian.toArgb())
        )

        val app = application as FalaTApp
        val coordinator = app.coordinator
        coordinator.warmupOnLaunch()
        handleIncomingIntent(intent)

        setContent {
            val config by coordinator.config.collectAsState()
            val accentPalette = remember(config.accentMode, config.accentPresetId, config.accentColorArgb) {
                AccentPalette.resolveFromConfig(config)
            }
            FalaTTheme(accentColorArgb = accentPalette.primaryArgb) {
                val state by coordinator.state.collectAsState()
                val history by coordinator.history.collectAsState()
                val modelLoaded by coordinator.isModelLoaded.collectAsState()
                val accent = FalaTAccent
                val strings = remember(config.appLanguage) {
                    AppStrings.forContext(this@MainActivity, config.appLanguage)
                }
                var selectedTab by rememberSaveable { mutableIntStateOf(0) }
                val pendingTab by requestedTabFlow.collectAsState()
                LaunchedEffect(pendingTab) {
                    val tab = pendingTab
                    if (tab != null) {
                        selectedTab = tab
                        requestedTabFlow.value = null
                    }
                }
                val snackbarHostState = remember { SnackbarHostState() }
                val uiScope = rememberCoroutineScope()

                LaunchedEffect(state, strings.copiedShort) {
                    val curState = state
                    if (selectedTab == 0 && curState is DictationState.Completed && curState.copiedToClipboard) {
                        snackbarHostState.showSnackbar(strings.copiedShort)
                    }
                }

                var overlayAllowed by remember { mutableStateOf(ClipboardHelper.canDrawOverlays(this@MainActivity)) }
                val bubbleVisible by OverlayDictationService.isBubbleVisibleFlow.collectAsState()
                var imeEnabled by remember { mutableStateOf(isOurImeEnabled(this@MainActivity)) }

                val lifecycleOwner = LocalLifecycleOwner.current
                LaunchedEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            overlayAllowed = ClipboardHelper.canDrawOverlays(this@MainActivity)
                            imeEnabled = isOurImeEnabled(this@MainActivity)
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                }

                Scaffold(
                    containerColor = FalaTColors.BgObsidian,
                    snackbarHost = {
                        SnackbarHost(snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = FalaTColors.SurfaceElevated,
                                contentColor = FalaTColors.TextPrimary,
                                actionColor = accent.primary
                            )
                        }
                    },
                    bottomBar = {
                        NavigationBar(containerColor = FalaTColors.SurfaceCard) {
                            val itemColors = NavigationBarItemDefaults.colors(
                                selectedIconColor = accent.primary,
                                selectedTextColor = accent.primary,
                                indicatorColor = accent.glow,
                                unselectedIconColor = FalaTColors.TextSecondary,
                                unselectedTextColor = FalaTColors.TextSecondary
                            )
                            NavigationBarItem(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                icon = { Icon(Icons.Rounded.Mic, contentDescription = null) },
                                label = { Text(strings.navHome) },
                                colors = itemColors
                            )
                            NavigationBarItem(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                icon = { Icon(Icons.Rounded.History, contentDescription = null) },
                                label = { Text(strings.navHistory) },
                                colors = itemColors
                            )
                            NavigationBarItem(
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                label = { Text(strings.navSettings) },
                                colors = itemColors
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (selectedTab) {
                            0 -> HomeScreen(
                                state = state,
                                config = config,
                                strings = strings,
                                overlayPermissionGranted = overlayAllowed,
                                bubbleRunning = bubbleVisible,
                                onToggleDictation = { handleMicToggle() },
                                onToggleBubble = { enable ->
                                    handleBubbleToggle(enable, strings) { msg ->
                                        uiScope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                },
                                onPickLanguage = { coordinator.updateLanguage(it) },
                                onImportAudioUri = { uri -> coordinator.transcribeSharedAudio(uri) },
                                onClearError = { coordinator.clearTransientError() }
                            )
                            1 -> HistoryScreen(
                                entries = history,
                                historyEnabled = config.saveHistory,
                                strings = strings,
                                onCopy = { text ->
                                    if (ClipboardHelper.copyToClipboard(this@MainActivity, text)) {
                                        uiScope.launch { snackbarHostState.showSnackbar(strings.textCopied) }
                                    }
                                },
                                onShare = { text -> ClipboardHelper.shareText(this@MainActivity, text, strings.shareChooserTitle) },
                                onDelete = { id -> app.historyRepo.delete(id) },
                                onClearAll = { app.historyRepo.clearAll() }
                            )
                            2 -> SettingsScreen(
                                config = config,
                                strings = strings,
                                modelLoaded = modelLoaded,
                                overlayPermissionGranted = overlayAllowed,
                                imeEnabled = imeEnabled,
                                onSelectAccentPreset = { coordinator.updateAccentPreset(it) },
                                onApplyCustomAccent = { coordinator.updateCustomAccentColor(it) },
                                onSelectAppLanguage = { coordinator.updateAppLanguage(it) },
                                onSelectLanguage = { coordinator.updateLanguage(it) },
                                onStyleCleanChanged = { coordinator.updateStyleClean(it) },
                                onVadAutoStopChanged = { coordinator.updateVadAutoStop(it) },
                                onVadSilenceMsChanged = { coordinator.updateVadSilenceMs(it) },
                                onKeepInRamChanged = { coordinator.updateKeepModelInRam(it) },
                                onToggleBubble = { enable ->
                                    handleBubbleToggle(enable, strings) { msg ->
                                        uiScope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                },
                                onOpenOverlayPermission = { ClipboardHelper.openOverlayPermissionSettings(this@MainActivity) },
                                onOpenImeSettings = {
                                    runCatching {
                                        startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                                    }
                                },
                                onShowImePicker = {
                                    val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                                    imm.showInputMethodPicker()
                                },
                                onFixedNotifChanged = { enable ->
                                    coordinator.updateFixedNotification(enable)
                                    if (enable) {
                                        ensureNotificationPermission()
                                        if (!coordinator.hasRecordAudioPermission()) {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                        OverlayDictationService.showFixedNotification(this@MainActivity)
                                    } else if (!OverlayDictationService.isBubbleVisible) {
                                        OverlayDictationService.hideAll(this@MainActivity)
                                    }
                                },
                                onFixedNotifDelayChanged = { coordinator.updateFixedNotificationDelayMs(it) },
                                onHistoryLimitChanged = { coordinator.updateHistoryLimit(it) },
                                onClearHistory = {
                                    app.historyRepo.clearAll()
                                    uiScope.launch { snackbarHostState.showSnackbar(strings.historyCleared) }
                                },
                                onOpenWebsite = {
                                    ClipboardHelper.openExternalUrl(this@MainActivity, EDVAN_WEBSITE_URL)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val coordinator = (application as FalaTApp).coordinator
        runCatching {
            when (intent.action) {
                Intent.ACTION_SEND -> {
                    val streamUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(Intent.EXTRA_STREAM)
                    }
                    if (streamUri != null) {
                        coordinator.transcribeSharedAudio(streamUri)
                    }
                }
                ACTION_START_DICTATION -> handleMicToggle()
                ACTION_OPEN_SETTINGS -> requestedTabFlow.value = 2
                ACTION_REQUEST_MIC_PERMISSION -> {
                    if (!coordinator.hasRecordAudioPermission()) {
                        pendingDictateAfterMicPerm = true
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            }
        }
    }

    private fun handleMicToggle() {
        runCatching {
            val coordinator = (application as FalaTApp).coordinator
            if (!coordinator.hasRecordAudioPermission()) {
                pendingDictateAfterMicPerm = true
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                return
            }
            coordinator.toggleDictation(
                source = DictationSource.MICROPHONE,
                delayMs = 0,
                deliverToClipboard = true
            )
        }
    }

    private fun handleBubbleToggle(enable: Boolean, strings: AppStrings, notifyUser: (String) -> Unit) {
        val coordinator = (application as FalaTApp).coordinator
        if (!enable) {
            coordinator.setBubbleEnabledPreference(false)
            OverlayDictationService.hideBubble(this)
            notifyUser(strings.bubbleHidden)
            return
        }

        if (!ClipboardHelper.canDrawOverlays(this)) {
            ClipboardHelper.openOverlayPermissionSettings(this)
            notifyUser(strings.overlayPermissionPrompt)
            return
        }

        ensureNotificationPermission()
        if (!coordinator.hasRecordAudioPermission()) {
            pendingBubbleAfterMicPerm = true
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        startBubbleSafely()
        notifyUser(strings.bubbleEnabledMsg)
    }

    private fun startBubbleSafely() {
        (application as FalaTApp).coordinator.setBubbleEnabledPreference(true)
        OverlayDictationService.showBubble(this)
    }

    private fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    companion object {
        const val EDVAN_WEBSITE_URL = "https://edvan.org"
        const val ACTION_START_DICTATION = "com.edvan.falat.action.START_DICTATION"
        const val ACTION_OPEN_SETTINGS = "com.edvan.falat.action.OPEN_SETTINGS"
        const val ACTION_REQUEST_MIC_PERMISSION = "com.edvan.falat.action.REQUEST_MIC_PERMISSION"

        fun isOurImeEnabled(context: Context): Boolean {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                ?: return false
            val targetCls = FalaTImeService::class.java.name
            return imm.enabledInputMethodList.any {
                it.packageName == context.packageName && it.serviceName == targetCls
            }
        }
    }
}
