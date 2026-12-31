package com.edvan.falat

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.content.ComponentCallbacks2
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.ImageView
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.edvan.falat.data.AppLanguage
import com.edvan.falat.data.AppStrings
import com.edvan.falat.data.DictationSource
import com.edvan.falat.data.DictationState
import com.edvan.falat.data.ResolvedUiLocale
import com.edvan.falat.data.SpeechConfig
import com.edvan.falat.data.SpeechPreferences
import com.edvan.falat.data.SupportedLanguage
import com.edvan.falat.ime.FalaTImeService
import com.edvan.falat.service.BubbleOverlayView
import com.edvan.falat.service.OverlayDictationService
import com.edvan.falat.system.ClipboardHelper
import com.edvan.falat.system.MemoryHealthLevel
import com.edvan.falat.system.RamBadgeEvaluation
import com.edvan.falat.ui.theme.AccentPalette
import com.edvan.falat.ui.theme.AccentPreset
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.O, Build.VERSION_CODES.R, Build.VERSION_CODES.TIRAMISU, Build.VERSION_CODES.UPSIDE_DOWN_CAKE, Build.VERSION_CODES.VANILLA_ICE_CREAM])
class FalaTRobolectricTest {

    @Test
    fun manifestContainsZeroNetworkOrRestrictedPermissions() {
        val ctx = ApplicationProvider.getApplicationContext<FalaTApp>()
        val pkgInfo = ctx.packageManager.getPackageInfo(
            ctx.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES
        )
        val perms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        val servicePerms = pkgInfo.services?.mapNotNull { it.permission }?.toSet().orEmpty()

        assertFalse("App must NEVER declare INTERNET permission", perms.contains(Manifest.permission.INTERNET))
        assertFalse("App must NEVER declare ACCESS_NETWORK_STATE", perms.contains(Manifest.permission.ACCESS_NETWORK_STATE))
        assertFalse("App must NEVER request BIND_ACCESSIBILITY_SERVICE", perms.contains(Manifest.permission.BIND_ACCESSIBILITY_SERVICE))
        assertFalse("Services must NEVER bind AccessibilityService", servicePerms.contains(Manifest.permission.BIND_ACCESSIBILITY_SERVICE))
        assertFalse("App must NEVER declare READ_SMS", perms.contains(Manifest.permission.READ_SMS))
        assertFalse("App must NEVER declare RECEIVE_SMS", perms.contains(Manifest.permission.RECEIVE_SMS))
        assertFalse("App must NEVER declare BIND_NOTIFICATION_LISTENER_SERVICE", perms.contains(Manifest.permission.BIND_NOTIFICATION_LISTENER_SERVICE))
        assertFalse("App must NEVER declare QUERY_ALL_PACKAGES", perms.contains(Manifest.permission.QUERY_ALL_PACKAGES))

        val resolvedAcc = ctx.packageManager.queryIntentServices(
            Intent(AccessibilityService.SERVICE_INTERFACE).setPackage(ctx.packageName),
            PackageManager.MATCH_ALL
        )
        assertTrue("Manifest must export zero AccessibilityServices", resolvedAcc.isEmpty())

        assertTrue(perms.contains(Manifest.permission.RECORD_AUDIO))
        assertTrue(perms.contains(Manifest.permission.SYSTEM_ALERT_WINDOW))
        assertTrue(perms.contains(Manifest.permission.FOREGROUND_SERVICE))
    }

    @Test
    fun mainActivityLaunchesSafelyAndHandlesOpenSettingsIntentAcrossAllTargetSdks() {
        val settingsIntent = Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java).apply {
            action = MainActivity.ACTION_OPEN_SETTINGS
        }
        val controller = Robolectric.buildActivity(MainActivity::class.java, settingsIntent).setup()
        val activity = controller.get()
        assertNotNull(activity)
        controller.pause().stop().destroy()
    }

    @Test
    fun overlayServiceHandlesCommandsAndTranscribingStateWithoutPermissionCrashing() {
        val app = ApplicationProvider.getApplicationContext<FalaTApp>()
        val controller = Robolectric.buildService(OverlayDictationService::class.java).create()
        val service = controller.get()
        val showIntent = Intent(service, OverlayDictationService::class.java).apply {
            action = OverlayDictationService.ACTION_SHOW_FIXED_NOTIFICATION
        }
        service.onStartCommand(showIntent, 0, 1)

        // Ensure Transcribing state is locked and BubbleOverlayView transitions safely
        app.coordinator.setStateForTest(DictationState.Transcribing(DictationSource.FLOATING_BUBBLE))
        val bubble = BubbleOverlayView(service)
        bubble.updateState(BubbleOverlayView.VisualMode.TRANSCRIBING)
        bubble.updateState(BubbleOverlayView.VisualMode.IDLE)

        app.coordinator.setStateForTest(DictationState.Idle)
        val hideIntent = Intent(service, OverlayDictationService::class.java).apply {
            action = OverlayDictationService.ACTION_HIDE_ALL
        }
        service.onStartCommand(hideIntent, 0, 2)
        controller.destroy()
    }

    @Test
    fun imeServiceCreatesRefinedFixedHeightKeyboardWithLockedProcessingState() {
        val app = ApplicationProvider.getApplicationContext<FalaTApp>()
        app.coordinator.setStateForTest(DictationState.Idle)

        val controller = Robolectric.buildService(FalaTImeService::class.java).create()
        val ime = controller.get()
        val view = ime.onCreateInputView()
        assertNotNull(view)

        // 1. Fixed stable container height > 0
        val shell = ime.contentShell!!
        val initialHeight = shell.layoutParams.height
        assertTrue(initialHeight > 0)

        // 2. Header has "FalaT" (zero "Voz"), settings gear before PT-BR
        val topBar = ime.topBarView!!
        val headerTexts = (0 until topBar.childCount)
            .map { topBar.getChildAt(it) }
            .filterIsInstance<TextView>()
            .map { it.text.toString() }
        assertTrue(headerTexts.contains("FalaT"))
        assertFalse(headerTexts.any { it.contains("Voz", ignoreCase = true) })
        val gearIdx = topBar.indexOfChild(ime.settingsButton)
        val langIdx = topBar.indexOfChild(ime.langChip)
        assertTrue("Settings icon must sit to the left of PT-BR tag", gearIdx >= 0 && gearIdx < langIdx)

        // Settings gear launches MainActivity straight into Settings
        ime.settingsButton!!.performClick()
        val startedIntent = shadowOf(ime).nextStartedActivity
        assertEquals(MainActivity.ACTION_OPEN_SETTINGS, startedIntent?.action)

        // Inline language selector opens inside center area without leaving IME or changing fixed 282dp height
        assertFalse(ime.isLanguagePickerVisible)
        ime.langChip!!.performClick()
        assertEquals(null, shadowOf(ime).nextStartedActivity)
        assertTrue(ime.isLanguagePickerVisible)
        assertEquals(View.VISIBLE, ime.languagePickerPanel!!.visibility)
        assertEquals(View.GONE, ime.centerCardView!!.visibility)
        assertEquals(initialHeight, shell.layoutParams.height)
        assertEquals(SupportedLanguage.entries.size, ime.languagePickerList!!.childCount)

        // Tapping chip again toggles back to main voice view
        ime.langChip!!.performClick()
        assertFalse(ime.isLanguagePickerVisible)
        assertEquals(View.GONE, ime.languagePickerPanel!!.visibility)
        assertEquals(View.VISIBLE, ime.centerCardView!!.visibility)

        // Selecting Greek inline updates prefs, header chip, localized Space label, and closes picker
        ime.langChip!!.performClick()
        assertTrue(ime.isLanguagePickerVisible)
        val greekIdx = SupportedLanguage.entries.indexOf(SupportedLanguage.GREEK)
        ime.languagePickerList!!.getChildAt(greekIdx).performClick()
        shadowOf(android.os.Looper.getMainLooper()).idle()
        assertFalse(ime.isLanguagePickerVisible)
        assertEquals(View.VISIBLE, ime.centerCardView!!.visibility)
        assertEquals("EL", ime.langChip!!.text.toString())
        assertEquals("Κενό", ime.spaceKey!!.text.toString())
        awaitLanguageCode(app, "el")

        // Restore Portuguese via inline PT selection and confirm DataStore flush completes
        ime.langChip!!.performClick()
        val ptIdx = SupportedLanguage.entries.indexOf(SupportedLanguage.PORTUGUESE)
        ime.languagePickerList!!.getChildAt(ptIdx).performClick()
        awaitLanguageCode(app, "pt")
        assertEquals("PT-BR", ime.langChip!!.text.toString())
        assertEquals("Espaço", ime.spaceKey!!.text.toString())

        // 3. Space key translates cleanly by active language and Backspace/Enter keys use pure vector ImageViews (no text labels)
        assertEquals("Espaço", ime.spaceKey!!.text.toString())
        assertEquals("Space", FalaTImeService.spaceLabelFor("en"))
        assertEquals("Espacio", FalaTImeService.spaceLabelFor("es"))
        assertEquals("Κενό", FalaTImeService.spaceLabelFor("el"))

        val bs = ime.backspaceKey!!
        assertTrue((0 until bs.childCount).any { bs.getChildAt(it) is ImageView })
        assertFalse((0 until bs.childCount).any { bs.getChildAt(it) is TextView })

        val enter = ime.enterKey!!
        assertTrue((0 until enter.childCount).any { enter.getChildAt(it) is ImageView })
        assertFalse((0 until enter.childCount).any { enter.getChildAt(it) is TextView })

        val now = SystemClock.uptimeMillis()
        assertTrue(bs.dispatchTouchEvent(MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, 10f, 10f, 0)))
        assertTrue(bs.dispatchTouchEvent(MotionEvent.obtain(now, now + 20, MotionEvent.ACTION_UP, 10f, 10f, 0)))
        assertTrue(enter.dispatchTouchEvent(MotionEvent.obtain(now + 40, now + 40, MotionEvent.ACTION_DOWN, 10f, 10f, 0)))
        assertTrue(enter.dispatchTouchEvent(MotionEvent.obtain(now + 40, now + 60, MotionEvent.ACTION_UP, 10f, 10f, 0)))

        // Ensure top-right keyboard switch button is a crisp icon-only ImageView (zero visible text)
        val switchBtn = ime.switchKeyboardButton!!
        assertNotNull(switchBtn.drawable)
        assertEquals(View.VISIBLE, switchBtn.visibility)
        assertFalse(headerTexts.any { it.equals("Teclado", ignoreCase = true) || it.equals("Keyboard", ignoreCase = true) })

        // Ensure explicit PT-BR app language for Portuguese UI assertions before testing EN/ES live swap
        app.coordinator.updateAppLanguage("pt")
        awaitAppLanguage(app, "pt")
        assertEquals("Teclado", switchBtn.contentDescription.toString())

        // Verify subtle real-time RAM badge inside center card + lifecycle start/stop without breaking 282dp height
        val badge = ime.ramBadgeContainer!!
        val badgeText = ime.ramBadgeLabel!!
        assertEquals(ime.centerCardView, badge.parent)
        assertEquals(View.VISIBLE, badge.visibility)
        val statusLp = ime.statusLabel!!.layoutParams as android.widget.LinearLayout.LayoutParams
        val expectedMargin = (72 * ime.resources.displayMetrics.density).toInt()
        assertTrue("Status label must reserve horizontal space to prevent badge overlap", statusLp.marginEnd >= expectedMargin)

        assertFalse("Polling must not run before onStartInputView", ime.isRamPollingActive)
        ime.onStartInputView(EditorInfo(), false)
        shadowOf(android.os.Looper.getMainLooper()).idle()
        assertTrue("Polling should activate while IME input view is visible", ime.isRamPollingActive)

        ime.applyRamEvaluation(RamBadgeEvaluation(102, MemoryHealthLevel.HEALTHY))
        assertEquals("102 MB", badgeText.text.toString())
        assertEquals(android.graphics.Color.parseColor("#BBF7D0"), badgeText.currentTextColor)
        ime.applyRamEvaluation(RamBadgeEvaluation(790, MemoryHealthLevel.WARNING))
        assertEquals("790 MB", badgeText.text.toString())
        assertEquals(android.graphics.Color.parseColor("#FDE68A"), badgeText.currentTextColor)
        ime.applyRamEvaluation(RamBadgeEvaluation(1450, MemoryHealthLevel.CRITICAL))
        assertEquals("1450 MB", badgeText.text.toString())
        assertEquals(android.graphics.Color.parseColor("#FECACA"), badgeText.currentTextColor)

        ime.onFinishInputView(true)
        shadowOf(android.os.Looper.getMainLooper()).idle()
        assertFalse("Polling must stop on onFinishInputView for zero background drain", ime.isRamPollingActive)
        assertEquals(initialHeight, shell.layoutParams.height)

        // 4. Listening shows concise "Ouvindo..." with zero VAD/technical phrases
        app.coordinator.setStateForTest(DictationState.Listening(DictationSource.VOICE_KEYBOARD, 0.4f, true, 5000L))
        shadowOf(android.os.Looper.getMainLooper()).idle()
        val listeningStatus = ime.statusLabel!!.text.toString()
        assertEquals("Ouvindo...", listeningStatus)
        assertFalse(listeningStatus.contains("VAD", ignoreCase = true))
        assertFalse(listeningStatus.contains("Silero", ignoreCase = true))

        // Live App Language Switcher updates IME immediately: PT-BR -> EN -> ES -> PT-BR
        app.coordinator.updateAppLanguage("en")
        awaitAppLanguage(app, "en")
        assertEquals("Keyboard", switchBtn.contentDescription.toString())
        assertEquals("Listening...", ime.statusLabel!!.text.toString())

        app.coordinator.updateAppLanguage("es")
        awaitAppLanguage(app, "es")
        assertEquals("Teclado", switchBtn.contentDescription.toString())
        assertEquals("Escuchando...", ime.statusLabel!!.text.toString())

        app.coordinator.updateAppLanguage("pt")
        awaitAppLanguage(app, "pt")
        assertEquals("Ouvindo...", ime.statusLabel!!.text.toString())

        // 5. Transcribing locks CTA button and displays rotating spinner + "Transcrevendo..."
        app.coordinator.setStateForTest(DictationState.Transcribing(DictationSource.VOICE_KEYBOARD))
        shadowOf(android.os.Looper.getMainLooper()).idle()
        val cta = ime.micActionContainer!!
        assertFalse("Main button must be disabled while transcribing", cta.isEnabled)
        assertFalse("Main button must be non-clickable while transcribing", cta.isClickable)
        assertEquals(View.VISIBLE, ime.micSpinner!!.visibility)
        assertEquals("Transcrevendo...", ime.micButtonLabel!!.text.toString())

        // Restore default system appLanguage so subsequent fresh-default assertions match clean state
        app.coordinator.updateAppLanguage(AppLanguage.SYSTEM.code)
        awaitAppLanguage(app, AppLanguage.SYSTEM.code)
        app.coordinator.setStateForTest(DictationState.Idle)
        controller.destroy()
    }

    @Test
    fun appLanguageResolvesSystemLocaleAndExplicitChoices() {
        assertEquals(ResolvedUiLocale.PT_BR, AppStrings.resolveLocale("system", Locale("pt", "BR")))
        assertEquals(ResolvedUiLocale.ES, AppStrings.resolveLocale("system", Locale("es", "ES")))
        assertEquals(ResolvedUiLocale.EN, AppStrings.resolveLocale("system", Locale("en", "US")))
        assertEquals(ResolvedUiLocale.EN, AppStrings.resolveLocale("system", Locale("fr", "FR")))
        assertEquals(ResolvedUiLocale.PT_BR, AppStrings.resolveLocale("pt", Locale("en", "US")))
        assertEquals(ResolvedUiLocale.EN, AppStrings.resolveLocale("en", Locale("pt", "BR")))
        assertEquals(ResolvedUiLocale.ES, AppStrings.resolveLocale("es", Locale("pt", "BR")))

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val ctx = ApplicationProvider.getApplicationContext<FalaTApp>()
            val lm = ctx.getSystemService(android.app.LocaleManager::class.java)
            val prev = lm.applicationLocales
            try {
                lm.applicationLocales = android.os.LocaleList.forLanguageTags("pt-BR")
                assertEquals(ResolvedUiLocale.PT_BR, AppStrings.forContext(ctx, AppLanguage.SYSTEM.code).locale)
                lm.applicationLocales = android.os.LocaleList.forLanguageTags("es-ES")
                assertEquals(ResolvedUiLocale.ES, AppStrings.forContext(ctx, AppLanguage.SYSTEM.code).locale)
            } finally {
                lm.applicationLocales = prev
            }
        }
    }

    @Test
    fun websiteShortcutLaunchesViewIntentToEdvanOrgWithoutInternetPermission() {
        val ctx = ApplicationProvider.getApplicationContext<FalaTApp>()
        val ok = ClipboardHelper.openExternalUrl(ctx, MainActivity.EDVAN_WEBSITE_URL)
        assertTrue(ok)
        val launched = shadowOf(ctx).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, launched?.action)
        assertEquals(Uri.parse("https://edvan.org"), launched?.data)
    }

    @Test
    fun supportedLanguagesIncludeAllFourteenNativeAndGreek() {
        assertEquals("auto", SupportedLanguage.AUTO.code)
        assertEquals("pt", SupportedLanguage.fromCode("PT").code)
        assertEquals(SupportedLanguage.GREEK, SupportedLanguage.fromCode("el"))
        assertEquals("Grego", SupportedLanguage.GREEK.label)
        assertEquals("EL", SupportedLanguage.GREEK.shortTag)
        assertEquals(15, SupportedLanguage.entries.size)
    }

    @Test
    fun freshInstallDefaultsMatchRequiredProfile() = runBlocking {
        val defaultCfg = SpeechConfig()
        assertEquals(AppLanguage.SYSTEM.code, defaultCfg.appLanguage)
        assertEquals("pt", defaultCfg.languageCode)
        assertTrue(defaultCfg.transcriptStyleClean)
        assertFalse(defaultCfg.vadAutoStopEnabled)
        assertFalse(defaultCfg.keepModelInRam)
        assertFalse(defaultCfg.floatingBubbleEnabled)
        assertFalse(defaultCfg.fixedNotificationEnabled)
        assertEquals(5, defaultCfg.historyLimit)
        assertEquals(AccentPalette.MODE_PRESET, defaultCfg.accentMode)
        assertEquals(AccentPreset.ROSE.id, defaultCfg.accentPresetId)
        assertEquals(AccentPreset.ROSE.argb, defaultCfg.accentColorArgb)

        val ctx = ApplicationProvider.getApplicationContext<FalaTApp>()
        val freshPrefsCfg = SpeechPreferences(ctx).configFlow.first()
        assertEquals(AppLanguage.SYSTEM.code, freshPrefsCfg.appLanguage)
        assertEquals("pt", freshPrefsCfg.languageCode)
        assertTrue(freshPrefsCfg.transcriptStyleClean)
        assertFalse(freshPrefsCfg.vadAutoStopEnabled)
        assertFalse(freshPrefsCfg.keepModelInRam)
        assertFalse(freshPrefsCfg.floatingBubbleEnabled)
        assertFalse(freshPrefsCfg.fixedNotificationEnabled)
        assertEquals(5, freshPrefsCfg.historyLimit)
        assertEquals(AccentPalette.MODE_PRESET, freshPrefsCfg.accentMode)
        assertEquals(AccentPreset.ROSE.id, freshPrefsCfg.accentPresetId)
        assertEquals(AccentPreset.ROSE.argb, freshPrefsCfg.accentColorArgb)
    }

    @Test
    fun trimMemorySkipsActiveDictationAndSafeWhenIdle() {
        val app = ApplicationProvider.getApplicationContext<FalaTApp>()
        app.coordinator.setStateForTest(DictationState.Transcribing(DictationSource.MICROPHONE))
        app.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_BACKGROUND)
        assertEquals(DictationState.Transcribing(DictationSource.MICROPHONE), app.coordinator.state.value)

        app.coordinator.setStateForTest(DictationState.Idle)
        app.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_BACKGROUND)
        assertFalse(app.coordinator.isModelLoaded.value)
    }

    private fun awaitLanguageCode(app: FalaTApp, expected: String) = runBlocking {
        val deadline = System.currentTimeMillis() + 3000L
        while (app.coordinator.config.value.languageCode != expected && System.currentTimeMillis() < deadline) {
            shadowOf(android.os.Looper.getMainLooper()).idle()
            delay(15L)
        }
        assertEquals(expected, app.coordinator.config.value.languageCode)
    }

    private fun awaitAppLanguage(app: FalaTApp, expected: String) = runBlocking {
        val deadline = System.currentTimeMillis() + 3000L
        while (app.coordinator.config.value.appLanguage != expected && System.currentTimeMillis() < deadline) {
            shadowOf(android.os.Looper.getMainLooper()).idle()
            delay(15L)
        }
        assertEquals(expected, app.coordinator.config.value.appLanguage)
    }
}
