package com.edvan.falat

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import com.edvan.falat.data.SpeechConfig
import com.edvan.falat.ime.FalaTImeService
import com.edvan.falat.service.BubbleOverlayView
import com.edvan.falat.system.LauncherIconManager
import com.edvan.falat.ui.theme.AccentPalette
import com.edvan.falat.ui.theme.AccentPreset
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
class AccentPaletteAndLauncherTest {

    @Test
    fun presetsAndWcagContrastRulesHoldAcrossLightAndDarkColors() {
        assertEquals(6, AccentPreset.entries.size)
        assertEquals(0xFFFF2E88.toInt(), AccentPreset.ROSE.argb)
        assertEquals(0xFF2F8EFF.toInt(), AccentPreset.BLUE.argb)
        assertEquals(0xFF34C77B.toInt(), AccentPreset.GREEN.argb)
        assertEquals(0xFFF59342.toInt(), AccentPreset.ORANGE.argb)
        assertEquals(0xFF8E7CFF.toInt(), AccentPreset.LAVENDER.argb)
        assertEquals(0xFF9CA3AF.toInt(), AccentPreset.GRAY.argb)

        // Saturated medium/deep colors keep crisp white foreground labels
        assertEquals(Color.WHITE, AccentPalette.onPrimaryArgb(AccentPreset.ROSE.argb))
        assertEquals(Color.WHITE, AccentPalette.onPrimaryArgb(AccentPreset.BLUE.argb))
        assertEquals(Color.WHITE, AccentPalette.onPrimaryArgb(AccentPreset.LAVENDER.argb))
        assertEquals(Color.WHITE, AccentPalette.onPrimaryArgb(Color.BLACK))

        // Bright / light colors automatically switch foreground to dark obsidian (#0B0C11)
        val darkInk = 0xFF0B0C11.toInt()
        assertEquals(darkInk, AccentPalette.onPrimaryArgb(AccentPreset.GREEN.argb))
        assertEquals(darkInk, AccentPalette.onPrimaryArgb(AccentPreset.ORANGE.argb))
        assertEquals(darkInk, AccentPalette.onPrimaryArgb(AccentPreset.GRAY.argb))
        assertEquals(darkInk, AccentPalette.onPrimaryArgb(Color.YELLOW))
        assertEquals(darkInk, AccentPalette.onPrimaryArgb(Color.CYAN))
        assertEquals(darkInk, AccentPalette.onPrimaryArgb(Color.WHITE))
    }

    @Test
    fun nearestPresetMapsHsvSpectrumAndNeutralsAccurately() {
        assertEquals(AccentPreset.GRAY, AccentPalette.nearestPreset(Color.WHITE))
        assertEquals(AccentPreset.GRAY, AccentPalette.nearestPreset(Color.BLACK))
        assertEquals(AccentPreset.GRAY, AccentPalette.nearestPreset(Color.parseColor("#6B7280")))

        assertEquals(AccentPreset.BLUE, AccentPalette.nearestPreset(Color.parseColor("#007BFF")))
        assertEquals(AccentPreset.GREEN, AccentPalette.nearestPreset(Color.parseColor("#10B981")))
        assertEquals(AccentPreset.ORANGE, AccentPalette.nearestPreset(Color.parseColor("#FFCC00")))
        assertEquals(AccentPreset.LAVENDER, AccentPalette.nearestPreset(Color.parseColor("#7C3AED")))
        assertEquals(AccentPreset.ROSE, AccentPalette.nearestPreset(Color.parseColor("#E11D48")))
    }

    @Test
    fun manifestDeclaresSixLauncherAliasesAndSwitchesSafelyKeepingExactlyOneActive() {
        val ctx = ApplicationProvider.getApplicationContext<FalaTApp>()
        val pm = ctx.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(ctx.packageName)

        // Default initial install state: Rose enabled, others disabled (verified via getActivityInfo + queryIntentActivities)
        for (preset in AccentPreset.entries) {
            val cn = LauncherIconManager.componentNameFor(ctx, preset)
            val ai = pm.getActivityInfo(cn, PackageManager.MATCH_DISABLED_COMPONENTS)
            assertEquals("Alias must target MainActivity", MainActivity::class.java.name, ai.targetActivity)
            assertEquals("Default enabled flag mismatch for $preset", preset == AccentPreset.ROSE, ai.enabled)
            assertTrue("Launcher alias must be exported", ai.exported)
        }
        val launcherMatches = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_DISABLED_COMPONENTS)
        if (launcherMatches.isNotEmpty()) {
            val resolvedClasses = launcherMatches.mapNotNull { it.activityInfo?.name }.toSet()
            for (preset in AccentPreset.entries) {
                assertTrue("Missing launcher alias ${preset.launcherAliasClassName}", resolvedClasses.contains(preset.launcherAliasClassName))
            }
        }
        assertEquals(listOf(AccentPreset.ROSE), LauncherIconManager.activePresets(ctx))

        // Switch through every preset + custom color: ALWAYS strictly 1 launcher active
        val sequence = listOf(
            AccentPreset.BLUE,
            AccentPreset.GREEN,
            AccentPreset.ORANGE,
            AccentPreset.LAVENDER,
            AccentPreset.GRAY,
            AccentPreset.ROSE
        )
        for (target in sequence) {
            assertTrue(LauncherIconManager.applyPreset(ctx, target))
            val activeNow = LauncherIconManager.activePresets(ctx)
            assertEquals("Expected strictly 1 active launcher for $target", listOf(target), activeNow)
            val cn = ComponentName(ctx.packageName, target.launcherAliasClassName)
            assertEquals(PackageManager.COMPONENT_ENABLED_STATE_ENABLED, pm.getComponentEnabledSetting(cn))
        }
    }

    @Test
    fun twoLayerVectorMarkAndLiveImeAndBubbleApplyDynamicAccentImmediately(): Unit = runBlocking {
        val app = ApplicationProvider.getApplicationContext<FalaTApp>()

        val mark = AccentPalette.createTwoLayerMarkDrawable(app, AccentPreset.BLUE.argb)
        assertNotNull(mark)
        assertEquals(2, (mark as LayerDrawable).numberOfLayers)

        val bubble = BubbleOverlayView(app)
        bubble.setAccentColor(AccentPreset.GREEN.argb)
        bubble.updateState(BubbleOverlayView.VisualMode.LISTENING, 0.5f)

        val imeController = Robolectric.buildService(FalaTImeService::class.java).create()
        val ime = imeController.get()
        ime.onCreateInputView()
        shadowOf(android.os.Looper.getMainLooper()).idle()

        // Switch preset to Blue via coordinator and await DataStore + UI sync
        app.coordinator.updateAccentPreset(AccentPreset.BLUE)
        awaitAccentConfig(app) { it.accentPresetId == AccentPreset.BLUE.id && it.accentColorArgb == AccentPreset.BLUE.argb }
        shadowOf(android.os.Looper.getMainLooper()).idle()

        assertEquals(AccentPreset.BLUE.argb, ime.activeAccent.primaryArgb)
        assertEquals(AccentPreset.BLUE.argb, ime.langChip!!.currentTextColor)
        assertEquals(Color.WHITE, ime.micButtonLabel!!.currentTextColor)
        val ctaFill = (ime.micActionContainer!!.background as GradientDrawable).color?.defaultColor
        assertEquals(AccentPreset.BLUE.argb, ctaFill)
        assertTrue(ime.logoView!!.drawable is LayerDrawable)

        // Switch to custom bright lime-yellow (#FACC15) -> nearest preset ORANGE + dark text on CTA
        val customBright = Color.parseColor("#FACC15")
        app.coordinator.updateCustomAccentColor(customBright)
        awaitAccentConfig(app) { it.accentMode == AccentPalette.MODE_CUSTOM && it.accentColorArgb == customBright }
        shadowOf(android.os.Looper.getMainLooper()).idle()

        assertEquals(0xFF0B0C11.toInt(), ime.micButtonLabel!!.currentTextColor)
        assertEquals(listOf(AccentPreset.ORANGE), LauncherIconManager.activePresets(app))

        // Restore official Rose default cleanly
        app.coordinator.updateAccentPreset(AccentPreset.ROSE)
        awaitAccentConfig(app) { it.accentPresetId == AccentPreset.ROSE.id && it.accentMode == AccentPalette.MODE_PRESET }
        shadowOf(android.os.Looper.getMainLooper()).idle()
        assertFalse(ime.activeAccent.isDarkOnPrimary)

        imeController.destroy()
    }

    private fun awaitAccentConfig(app: FalaTApp, predicate: (SpeechConfig) -> Boolean) = runBlocking {
        for (i in 0 until 40) {
            shadowOf(android.os.Looper.getMainLooper()).idle()
            val cur = app.coordinator.config.first()
            if (predicate(cur)) return@runBlocking
            delay(25)
        }
        val finalCfg = app.coordinator.config.first()
        assertTrue("Timed out waiting for accent config; actual=$finalCfg", predicate(finalCfg))
    }
}
