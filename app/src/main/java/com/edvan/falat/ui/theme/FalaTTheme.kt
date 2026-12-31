package com.edvan.falat.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object FalaTColors {
    val BgObsidian = Color(0xFF0B0C11)
    val SurfaceCard = Color(0xFF12141D)
    val SurfaceElevated = Color(0xFF1A1D29)
    val BorderSubtle = Color(0xFF262A3E)
    val PinkPrimary = Color(0xFFF43F8E)
    val PinkDeep = Color(0xFFEC4899)
    val PinkGlow = Color(0x3DF43F8E)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF94A3B8)
    val EmeraldOk = Color(0xFF10B981)
    val WarningAmber = Color(0xFFF59E0B)
}

private val DarkScheme = darkColorScheme(
    primary = FalaTColors.PinkPrimary,
    onPrimary = FalaTColors.TextPrimary,
    secondary = FalaTColors.PinkDeep,
    onSecondary = FalaTColors.TextPrimary,
    background = FalaTColors.BgObsidian,
    onBackground = FalaTColors.TextPrimary,
    surface = FalaTColors.SurfaceCard,
    onSurface = FalaTColors.TextPrimary,
    surfaceVariant = FalaTColors.SurfaceElevated,
    onSurfaceVariant = FalaTColors.TextSecondary,
    outline = FalaTColors.BorderSubtle
)

private val AppTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        color = FalaTColors.TextPrimary,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = FalaTColors.TextPrimary
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 24.sp,
        color = FalaTColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = FalaTColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = FalaTColors.TextSecondary
    )
)

@Composable
fun FalaTTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkScheme,
        typography = AppTypography,
        content = content
    )
}
