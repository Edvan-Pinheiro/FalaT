package com.edvan.falat.ui.theme

import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.drawable.Drawable
import android.graphics.drawable.LayerDrawable
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import com.edvan.falat.R
import com.edvan.falat.data.AppStrings
import com.edvan.falat.data.SpeechConfig
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Curated official FalaT accent presets, each backed by a matching adaptive launcher alias.
 */
enum class AccentPreset(
    val id: String,
    val argb: Int,
    val launcherAliasClassName: String
) {
    ROSE("rose", 0xFFFF2E88.toInt(), "com.edvan.falat.LauncherRose"),
    BLUE("blue", 0xFF2F8EFF.toInt(), "com.edvan.falat.LauncherBlue"),
    GREEN("green", 0xFF34C77B.toInt(), "com.edvan.falat.LauncherGreen"),
    ORANGE("orange", 0xFFF59342.toInt(), "com.edvan.falat.LauncherOrange"),
    LAVENDER("lavender", 0xFF8E7CFF.toInt(), "com.edvan.falat.LauncherLavender"),
    GRAY("gray", 0xFF9CA3AF.toInt(), "com.edvan.falat.LauncherGray");

    fun displayName(strings: AppStrings): String = when (this) {
        ROSE -> strings.accentPresetRose
        BLUE -> strings.accentPresetBlue
        GREEN -> strings.accentPresetGreen
        ORANGE -> strings.accentPresetOrange
        LAVENDER -> strings.accentPresetLavender
        GRAY -> strings.accentPresetGray
    }

    companion object {
        fun fromId(id: String?): AccentPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ROSE

        fun fromExactArgb(argb: Int): AccentPreset? {
            val opaque = argb or 0xFF000000.toInt()
            return entries.firstOrNull { it.argb == opaque }
        }
    }
}

/**
 * Derived color palette computed dynamically from the selected ARGB accent color.
 */
data class AccentColorPalette(
    val primaryArgb: Int,
    val primaryDarkArgb: Int,
    val glowArgb: Int,
    val haloSoftArgb: Int,
    val onPrimaryArgb: Int,
    val isDarkOnPrimary: Boolean
) {
    val primary: Color get() = Color(primaryArgb)
    val primaryDark: Color get() = Color(primaryDarkArgb)
    val glow: Color get() = Color(glowArgb)
    val haloSoft: Color get() = Color(haloSoftArgb)
    val onPrimary: Color get() = Color(onPrimaryArgb)
    val pillBackground: Color get() = Color(AccentPalette.withAlpha(primaryArgb, 0x24))
    val pillBorder: Color get() = Color(AccentPalette.withAlpha(primaryArgb, 0x70))
}

/**
 * Contrast math, nearest-preset matching, and layered vector drawable factory for FalaT accents.
 */
object AccentPalette {
    const val MODE_PRESET = "preset"
    const val MODE_CUSTOM = "custom"

    // Cutoff where #0B0C11 yields crisp ~7.7:1+ contrast over bright pastel/lime/orange/yellow hues,
    // while Rose, Blue, and Lavender preserve classic high-impact white foreground labeling.
    private const val LIGHT_LUMINANCE_THRESHOLD = 0.34
    private const val DARK_ON_PRIMARY = 0xFF0B0C11.toInt()
    private const val LIGHT_ON_PRIMARY = 0xFFFFFFFF.toInt()

    private val CHROMATIC_PRESETS = listOf(
        AccentPreset.ROSE,
        AccentPreset.BLUE,
        AccentPreset.GREEN,
        AccentPreset.ORANGE,
        AccentPreset.LAVENDER
    )

    fun opaque(argb: Int): Int = (argb and 0x00FFFFFF) or 0xFF000000.toInt()

    fun withAlpha(argb: Int, alphaByte: Int): Int =
        (argb and 0x00FFFFFF) or ((alphaByte and 0xFF) shl 24)

    fun relativeLuminance(argb: Int): Double {
        fun channel(component: Int): Double {
            val srgb = component / 255.0
            return if (srgb <= 0.04045) srgb / 12.92 else ((srgb + 0.055) / 1.055).pow(2.4)
        }
        val r = (argb ushr 16) and 0xFF
        val g = (argb ushr 8) and 0xFF
        val b = argb and 0xFF
        return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)
    }

    fun contrastRatio(fgArgb: Int, bgArgb: Int): Double {
        val l1 = relativeLuminance(fgArgb)
        val l2 = relativeLuminance(bgArgb)
        val hi = maxOf(l1, l2)
        val lo = minOf(l1, l2)
        return (hi + 0.05) / (lo + 0.05)
    }

    fun isLightAccent(argb: Int): Boolean = relativeLuminance(opaque(argb)) >= LIGHT_LUMINANCE_THRESHOLD

    fun onPrimaryArgb(argb: Int): Int = if (isLightAccent(argb)) DARK_ON_PRIMARY else LIGHT_ON_PRIMARY

    fun darkenArgb(argb: Int, factor: Float = 0.86f): Int {
        val c = opaque(argb)
        val clamped = factor.coerceIn(0.2f, 1.0f)
        val r = (((c ushr 16) and 0xFF) * clamped).roundToInt().coerceIn(0, 255)
        val g = (((c ushr 8) and 0xFF) * clamped).roundToInt().coerceIn(0, 255)
        val b = ((c and 0xFF) * clamped).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun paletteFor(argb: Int): AccentColorPalette {
        val primary = opaque(argb)
        val isDarkText = isLightAccent(primary)
        return AccentColorPalette(
            primaryArgb = primary,
            primaryDarkArgb = darkenArgb(primary, 0.86f),
            glowArgb = withAlpha(primary, 0x3D),
            haloSoftArgb = withAlpha(primary, 0x24),
            onPrimaryArgb = if (isDarkText) DARK_ON_PRIMARY else LIGHT_ON_PRIMARY,
            isDarkOnPrimary = isDarkText
        )
    }

    fun resolveFromConfig(config: SpeechConfig): AccentColorPalette {
        val resolvedArgb = if (config.accentMode == MODE_CUSTOM) {
            opaque(config.accentColorArgb)
        } else {
            AccentPreset.fromExactArgb(config.accentColorArgb)?.argb
                ?: AccentPreset.fromId(config.accentPresetId).argb
        }
        return paletteFor(resolvedArgb)
    }

    fun resolvePresetForConfig(config: SpeechConfig): AccentPreset {
        if (config.accentMode != MODE_CUSTOM) {
            return AccentPreset.fromId(config.accentPresetId)
        }
        return nearestPreset(config.accentColorArgb)
    }

    /**
     * Maps any custom ARGB color to the visually closest preset launcher icon.
     * Neutral/desaturated colors resolve to GRAY; chromatic colors match primarily by circular hue.
     */
    fun nearestPreset(argb: Int): AccentPreset {
        val opaqueColor = opaque(argb)
        AccentPreset.fromExactArgb(opaqueColor)?.let { return it }

        val targetHsv = FloatArray(3)
        AndroidColor.colorToHSV(opaqueColor, targetHsv)
        val saturation = targetHsv[1]
        val value = targetHsv[2]
        if (saturation < 0.18f || value < 0.15f) {
            return AccentPreset.GRAY
        }

        val presetHsv = FloatArray(3)
        var bestPreset = AccentPreset.ROSE
        var bestScore = Float.MAX_VALUE
        for (preset in CHROMATIC_PRESETS) {
            AndroidColor.colorToHSV(preset.argb, presetHsv)
            val rawDiff = abs(targetHsv[0] - presetHsv[0])
            val hueDist = min(rawDiff, 360f - rawDiff)
            val satDiff = abs(saturation - presetHsv[1])
            val valDiff = abs(value - presetHsv[2])
            val score = hueDist + (14f * satDiff) + (8f * valDiff)
            if (score < bestScore) {
                bestScore = score
                bestPreset = preset
            }
        }
        return bestPreset
    }

    /**
     * Builds the two-layer FalaT mark where T + megaphone stays pure white (#FFFFFF)
     * and ONLY the two sound wave strokes receive [accentArgb].
     */
    fun createTwoLayerMarkDrawable(context: Context, accentArgb: Int): LayerDrawable? {
        val base: Drawable = ContextCompat.getDrawable(context, R.drawable.ic_falat_mark_base)
            ?.mutate() ?: return null
        val waves: Drawable = ContextCompat.getDrawable(context, R.drawable.ic_falat_mark_waves)
            ?.mutate() ?: return null
        DrawableCompat.setTint(waves, opaque(accentArgb))
        return LayerDrawable(arrayOf(base, waves))
    }
}
