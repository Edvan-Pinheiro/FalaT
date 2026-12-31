package com.edvan.falat.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.edvan.falat.R
import com.edvan.falat.data.AppStrings
import com.edvan.falat.data.SpeechConfig
import com.edvan.falat.ui.theme.AccentPalette
import com.edvan.falat.ui.theme.AccentPreset
import com.edvan.falat.ui.theme.FalaTColors
import kotlin.math.roundToInt

/**
 * Pure two-layer vector FalaT logo: T + megaphone stay pure white while sound wave strokes tint dynamically.
 */
@Composable
fun FalaTLogoMark(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(id = R.drawable.ic_falat_mark_base),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
        Image(
            painter = painterResource(id = R.drawable.ic_falat_mark_waves),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(accentColor)
        )
    }
}

/**
 * Horizontal 7-swatch Accent Color selector (6 official presets + stylized rainbow custom trigger).
 */
@Composable
fun AccentColorSelectorSection(
    config: SpeechConfig,
    strings: AppStrings,
    onSelectPreset: (AccentPreset) -> Unit,
    onOpenCustomPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activePalette = AccentPalette.resolveFromConfig(config)
    val isCustomMode = config.accentMode == AccentPalette.MODE_CUSTOM
    val activePreset = AccentPreset.fromId(config.accentPresetId)
    val activeLabel = if (isCustomMode) {
        strings.accentCustomOptionLabel
    } else {
        activePreset.displayName(strings)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = FalaTColors.SurfaceCard,
        border = androidx.compose.foundation.BorderStroke(1.dp, FalaTColors.BorderSubtle)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = activePalette.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.accentColorTitle,
                        color = FalaTColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = activePalette.pillBackground,
                    border = androidx.compose.foundation.BorderStroke(1.dp, activePalette.pillBorder)
                ) {
                    Text(
                        text = activeLabel,
                        color = FalaTColors.TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AccentPreset.entries.forEach { preset ->
                    val isSelected = !isCustomMode && activePreset == preset
                    val swatchPalette = AccentPalette.paletteFor(preset.argb)
                    PresetColorSwatch(
                        color = swatchPalette.primary,
                        checkTint = swatchPalette.onPrimary,
                        selected = isSelected,
                        label = preset.displayName(strings),
                        testTag = "accent_preset_${preset.id}",
                        onClick = { onSelectPreset(preset) }
                    )
                }

                RainbowCustomSwatch(
                    selected = isCustomMode,
                    currentCustomColor = activePalette.primary,
                    label = strings.accentCustomOptionLabel,
                    onClick = onOpenCustomPicker
                )
            }
        }
    }
}

@Composable
private fun PresetColorSwatch(
    color: Color,
    checkTint: Color,
    selected: Boolean,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .testTag(testTag)
            .semantics {
                contentDescription = label
                this.selected = selected
            }
            .clip(CircleShape)
            .then(
                if (selected) {
                    Modifier
                        .border(2.5.dp, Color.White, CircleShape)
                        .padding(4.dp)
                } else {
                    Modifier.padding(2.dp)
                }
            )
            .clip(CircleShape)
            .background(color)
            .border(
                width = 1.dp,
                color = if (selected) Color.Transparent else Color.White.copy(alpha = 0.16f),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = checkTint,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun RainbowCustomSwatch(
    selected: Boolean,
    currentCustomColor: Color,
    label: String,
    onClick: () -> Unit
) {
    val rainbowStops = remember {
        listOf(
            Color(0xFFFF2E88),
            Color(0xFFF59342),
            Color(0xFFFACC15),
            Color(0xFF34C77B),
            Color(0xFF2F8EFF),
            Color(0xFF8E7CFF),
            Color(0xFFFF2E88)
        )
    }
    Box(
        modifier = Modifier
            .size(38.dp)
            .testTag("accent_custom_picker")
            .semantics {
                contentDescription = label
                this.selected = selected
            }
            .clip(CircleShape)
            .then(
                if (selected) {
                    Modifier
                        .border(2.5.dp, Color.White, CircleShape)
                        .padding(4.dp)
                } else {
                    Modifier.padding(2.dp)
                }
            )
            .clip(CircleShape)
            .background(Brush.sweepGradient(rainbowStops))
            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(if (selected) 16.dp else 18.dp)
                .clip(CircleShape)
                .background(if (selected) currentCustomColor else Color(0xCC0B0C11)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Colorize,
                contentDescription = null,
                tint = if (selected) {
                    Color(AccentPalette.onPrimaryArgb(currentCustomColor.toArgbInt()))
                } else {
                    Color.White
                },
                modifier = Modifier.size(11.dp)
            )
        }
    }
}

/**
 * Interactive modal HSV color picker (Hue bar + Saturation/Value 2D pad + live vector mark preview).
 */
@Composable
fun HsvColorPickerDialog(
    initialArgb: Int,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onApply: (Int) -> Unit
) {
    val initialHsv = remember(initialArgb) {
        FloatArray(3).also { AndroidColor.colorToHSV(AccentPalette.opaque(initialArgb), it) }
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0].coerceIn(0f, 360f)) }
    var sat by remember { mutableFloatStateOf(initialHsv[1].coerceIn(0f, 1f)) }
    var value by remember { mutableFloatStateOf(initialHsv[2].coerceIn(0f, 1f)) }

    val previewArgb = remember(hue, sat, value) {
        AndroidColor.HSVToColor(floatArrayOf(hue.coerceIn(0f, 359.9f), sat, value))
    }
    val previewPalette = remember(previewArgb) { AccentPalette.paletteFor(previewArgb) }
    val hexLabel = remember(previewArgb) {
        String.format("#%06X", previewArgb and 0x00FFFFFF)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = FalaTColors.SurfaceCard,
            border = androidx.compose.foundation.BorderStroke(1.dp, FalaTColors.BorderSubtle)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF14141E))
                                .border(1.dp, previewPalette.pillBorder, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            FalaTLogoMark(
                                accentColor = previewPalette.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column {
                            Text(
                                text = strings.accentCustomPickerTitle,
                                color = FalaTColors.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = hexLabel,
                                color = previewPalette.primary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.close,
                            tint = FalaTColors.TextSecondary
                        )
                    }
                }

                // 2D Saturation (X) / Value (Y) selection pad
                Text(
                    text = strings.accentShadeLabel,
                    color = FalaTColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                SaturationValuePad(
                    hue = hue,
                    sat = sat,
                    value = value,
                    onChange = { newSat, newVal ->
                        sat = newSat
                        value = newVal
                    }
                )

                // 1D Hue spectrum bar
                Text(
                    text = strings.accentHueLabel,
                    color = FalaTColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                HueSliderBar(
                    hue = hue,
                    onHueChange = { hue = it }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(strings.cancel, color = FalaTColors.TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onApply(previewArgb) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = previewPalette.primary,
                            contentColor = previewPalette.onPrimary
                        )
                    ) {
                        Text(strings.accentApplyLabel, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SaturationValuePad(
    hue: Float,
    sat: Float,
    value: Float,
    onChange: (Float, Float) -> Unit
) {
    val hueColor = remember(hue) {
        Color(AndroidColor.HSVToColor(floatArrayOf(hue.coerceIn(0f, 359.9f), 1f, 1f)))
    }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(164.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, FalaTColors.BorderSubtle, RoundedCornerShape(14.dp))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val s = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val v = (1f - offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                    onChange(s, v)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val s = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val v = (1f - change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                    onChange(s, v)
                }
            }
    ) {
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color.White, hueColor)),
            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)),
            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
        )
        val cx = (sat * size.width).coerceIn(8.dp.toPx(), size.width - 8.dp.toPx())
        val cy = ((1f - value) * size.height).coerceIn(8.dp.toPx(), size.height - 8.dp.toPx())
        drawCircle(
            color = Color.Black.copy(alpha = 0.55f),
            radius = 9.dp.toPx(),
            center = Offset(cx, cy),
            style = Stroke(width = 3.dp.toPx())
        )
        drawCircle(
            color = Color.White,
            radius = 8.dp.toPx(),
            center = Offset(cx, cy),
            style = Stroke(width = 2.dp.toPx())
        )
    }
}

@Composable
private fun HueSliderBar(
    hue: Float,
    onHueChange: (Float) -> Unit
) {
    val hueColors = remember {
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000)
        )
    }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .clip(RoundedCornerShape(13.dp))
            .border(1.dp, FalaTColors.BorderSubtle, RoundedCornerShape(13.dp))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val nextHue = (offset.x / size.width.toFloat()).coerceIn(0f, 1f) * 359f
                    onHueChange(nextHue)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val nextHue = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f) * 359f
                    onHueChange(nextHue)
                }
            }
    ) {
        drawRoundRect(
            brush = Brush.horizontalGradient(hueColors),
            cornerRadius = CornerRadius(13.dp.toPx(), 13.dp.toPx())
        )
        val x = ((hue / 359f) * size.width).coerceIn(10.dp.toPx(), size.width - 10.dp.toPx())
        val cy = size.height / 2f
        drawCircle(
            color = Color(0xFF0B0C11),
            radius = 10.dp.toPx(),
            center = Offset(x, cy)
        )
        drawCircle(
            color = Color.White,
            radius = 8.dp.toPx(),
            center = Offset(x, cy),
            style = Stroke(width = 2.5.dp.toPx())
        )
    }
}

private fun Color.toArgbInt(): Int {
    val a = (alpha * 255f).roundToInt().coerceIn(0, 255)
    val r = (red * 255f).roundToInt().coerceIn(0, 255)
    val g = (green * 255f).roundToInt().coerceIn(0, 255)
    val b = (blue * 255f).roundToInt().coerceIn(0, 255)
    return (a shl 24) or (r shl 16) or (g shl 8) or b
}
