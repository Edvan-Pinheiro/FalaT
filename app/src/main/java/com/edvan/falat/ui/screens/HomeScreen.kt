package com.edvan.falat.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.edvan.falat.R
import com.edvan.falat.data.AppStrings
import com.edvan.falat.data.DictationState
import com.edvan.falat.data.SpeechConfig
import com.edvan.falat.data.SupportedLanguage
import com.edvan.falat.ui.components.FalaTLogoMark
import com.edvan.falat.ui.theme.AccentPalette
import com.edvan.falat.ui.theme.FalaTAccent
import com.edvan.falat.ui.theme.FalaTColors
import com.edvan.falat.ui.wave.VoiceWaveDynamics

@Composable
fun HomeScreen(
    state: DictationState,
    config: SpeechConfig,
    strings: AppStrings,
    overlayPermissionGranted: Boolean,
    bubbleRunning: Boolean,
    onToggleDictation: () -> Unit,
    onToggleBubble: (Boolean) -> Unit,
    onPickLanguage: (String) -> Unit,
    onImportAudioUri: (Uri) -> Unit,
    onClearError: () -> Unit
) {
    val scroll = rememberScrollState()
    var showLangDialog by remember { mutableStateOf(false) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) onImportAudioUri(uri)
    }

    val isListening = state is DictationState.Listening
    val isBusy = state is DictationState.Transcribing || state is DictationState.LoadingModel
    val activeLang = SupportedLanguage.fromCode(config.languageCode)
    val accent = FalaTAccent

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Concise Brand Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FalaTLogoMark(
                    accentColor = accent.primary,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "FalaT",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = strings.offlineOnDevice,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = FalaTColors.SurfaceElevated,
                border = BorderStroke(1.dp, FalaTColors.EmeraldOk.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = FalaTColors.EmeraldOk,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = strings.offlineBadge,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = FalaTColors.EmeraldOk,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }

        // Floating Bubble Shortcut Card (concise labels)
        FloatingBubbleShortcutCard(
            enabled = config.floatingBubbleEnabled && overlayPermissionGranted,
            bubbleRunning = bubbleRunning,
            overlayPermissionGranted = overlayPermissionGranted,
            strings = strings,
            onToggle = onToggleBubble
        )

        // Hero Dictation Card (Home stays clean without showing past transcripts)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = FalaTColors.SurfaceCard),
            border = BorderStroke(
                width = if (isListening) 1.5.dp else 1.dp,
                color = if (isListening) accent.primary else FalaTColors.BorderSubtle
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = FalaTColors.SurfaceElevated,
                        border = BorderStroke(1.dp, FalaTColors.BorderSubtle),
                        modifier = Modifier.clickable { showLangDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = accent.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = activeLang.shortTag,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = FalaTColors.TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = FalaTColors.SurfaceElevated
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (config.vadAutoStopEnabled) accent.primary else FalaTColors.TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (config.vadAutoStopEnabled) strings.autoStopBadge else strings.manualBadge,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                VoiceWaveformBar(
                    isListening = isListening,
                    isBusy = isBusy,
                    level = (state as? DictationState.Listening)?.level ?: 0f
                )

                Spacer(modifier = Modifier.height(22.dp))

                MicHeroButton(
                    isListening = isListening,
                    isBusy = isBusy,
                    level = (state as? DictationState.Listening)?.level ?: 0f,
                    strings = strings,
                    onClick = onToggleDictation
                )

                Spacer(modifier = Modifier.height(18.dp))

                val statusHeadline = when (state) {
                    DictationState.Idle -> strings.tapToDictate
                    is DictationState.LoadingModel -> strings.preparing
                    is DictationState.Listening -> {
                        val secs = state.elapsedMs / 1000
                        val timeText = "%d:%02d".format(secs / 60, secs % 60)
                        strings.listeningWithTimer(timeText)
                    }
                    is DictationState.Transcribing -> strings.transcribing
                    is DictationState.Completed -> strings.copiedShort
                    is DictationState.Failed -> state.reason
                }

                Text(
                    text = statusHeadline,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = when (state) {
                            is DictationState.Failed -> FalaTColors.WarningAmber
                            is DictationState.Completed -> FalaTColors.EmeraldOk
                            else -> FalaTColors.TextPrimary
                        }
                    ),
                    textAlign = TextAlign.Center
                )

                if (state is DictationState.Failed) {
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(onClick = onClearError) {
                        Text(strings.dismiss, color = accent.primary)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = { audioPicker.launch("audio/*") },
                    enabled = !isListening && !isBusy,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, FalaTColors.BorderSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FalaTColors.TextPrimary)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AudioFile,
                        contentDescription = null,
                        tint = accent.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.importAudio)
                }
            }
        }
    }

    if (showLangDialog) {
        AlertDialog(
            onDismissRequest = { showLangDialog = false },
            containerColor = FalaTColors.SurfaceCard,
            title = { Text(strings.speechLanguageTitle) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SupportedLanguage.entries.forEach { lang ->
                        val selected = lang.code == config.languageCode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) accent.glow else Color.Transparent
                                )
                                .clickable {
                                    onPickLanguage(lang.code)
                                    showLangDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lang.displayName(strings.locale),
                                color = if (selected) accent.primary else FalaTColors.TextPrimary,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                            Text(
                                text = lang.shortTag,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLangDialog = false }) {
                    Text(strings.close, color = accent.primary)
                }
            }
        )
    }
}

@Composable
private fun FloatingBubbleShortcutCard(
    enabled: Boolean,
    bubbleRunning: Boolean,
    overlayPermissionGranted: Boolean,
    strings: AppStrings,
    onToggle: (Boolean) -> Unit
) {
    val accent = FalaTAccent
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!enabled) },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = FalaTColors.SurfaceCard),
        border = BorderStroke(
            width = 1.dp,
            color = if (bubbleRunning) accent.primary.copy(alpha = 0.7f) else FalaTColors.BorderSubtle
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(FalaTColors.SurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RadioButtonChecked,
                        contentDescription = null,
                        tint = if (bubbleRunning) accent.primary else FalaTColors.TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = strings.floatingBubble,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = when {
                            bubbleRunning -> strings.activeOnScreen
                            !overlayPermissionGranted -> strings.grantOverlay
                            else -> strings.shortcutOverApps
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
                checked = bubbleRunning || enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = accent.onPrimary,
                    checkedTrackColor = accent.primary,
                    uncheckedThumbColor = FalaTColors.TextSecondary,
                    uncheckedTrackColor = FalaTColors.SurfaceElevated
                )
            )
        }
    }
}

@Composable
private fun VoiceWaveformBar(
    isListening: Boolean,
    isBusy: Boolean,
    level: Float
) {
    val barCount = 20
    val dynamics = remember { VoiceWaveDynamics(barCount = barCount).apply { reset() } }
    var frameTick by remember { mutableLongStateOf(0L) }
    val latestListening by rememberUpdatedState(isListening)
    val latestBusy by rememberUpdatedState(isBusy)
    val latestLevel by rememberUpdatedState(level)

    LaunchedEffect(isListening || isBusy) {
        var lastNanos = 0L
        while (true) {
            val frameNanos = withFrameNanos { it }
            val dt = if (lastNanos == 0L) 0.016f else ((frameNanos - lastNanos) / 1_000_000_000f)
            lastNanos = frameNanos
            dynamics.step(
                dtSeconds = dt,
                targetLevel = latestLevel,
                isListening = latestListening,
                isBusy = latestBusy
            )
            frameTick = frameNanos
            if (!latestListening && !latestBusy && !dynamics.hasResidualMotion()) {
                break
            }
        }
    }

    val waveAccent = FalaTAccent.primary
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
    ) {
        @Suppress("UNUSED_EXPRESSION")
        frameTick
        val barWidth = 4.5.dp.toPx()
        val gap = 6.dp.toPx()
        val totalSpan = barCount * barWidth + (barCount - 1) * gap
        val startX = (size.width - totalSpan) * 0.5f
        val cy = size.height * 0.5f
        val minBarH = 5.dp.toPx()
        val maxBarH = (size.height - 4.dp.toPx()).coerceAtLeast(minBarH + 4.dp.toPx())
        val radius = CornerRadius(barWidth * 0.5f, barWidth * 0.5f)
        val active = isListening || isBusy || dynamics.hasResidualMotion()

        for (i in 0 until barCount) {
            val amp = dynamics.barAmplitudes[i]
            val alpha = if (active) dynamics.barAlphas[i] else 0.34f
            val barH = minBarH + (maxBarH - minBarH) * amp
            val x = startX + i * (barWidth + gap)
            val top = cy - barH * 0.5f

            if (amp > 0.12f) {
                val padX = 2.dp.toPx()
                val padY = 2.2.dp.toPx()
                drawRoundRect(
                    color = waveAccent.copy(alpha = (amp * 0.28f).coerceIn(0f, 0.32f)),
                    topLeft = Offset(x - padX, top - padY),
                    size = Size(barWidth + padX * 2f, barH + padY * 2f),
                    cornerRadius = CornerRadius(barWidth, barWidth)
                )
            }

            drawRoundRect(
                color = if (active) waveAccent.copy(alpha = alpha) else FalaTColors.BorderSubtle.copy(alpha = 0.9f),
                topLeft = Offset(x, top),
                size = Size(barWidth, barH),
                cornerRadius = radius
            )
        }
    }
}

@Composable
private fun MicHeroButton(
    isListening: Boolean,
    isBusy: Boolean,
    level: Float,
    strings: AppStrings,
    onClick: () -> Unit
) {
    val accent = FalaTAccent
    val pulse = if (isListening) 1.06f + level * 0.14f else 1f
    val animatedScale by animateFloatAsState(targetValue = pulse, label = "micPulse")

    Box(contentAlignment = Alignment.Center) {
        if (isListening) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .scale(animatedScale)
                    .clip(CircleShape)
                    .background(accent.glow)
            )
        }
        val activeColors = if (isBusy) {
            listOf(
                Color(AccentPalette.darkenArgb(accent.primaryArgb, 0.56f)),
                Color(AccentPalette.darkenArgb(accent.primaryArgb, 0.44f))
            )
        } else {
            listOf(accent.primary, accent.primaryDark)
        }
        val busySpinnerTint = Color(AccentPalette.onPrimaryArgb(AccentPalette.darkenArgb(accent.primaryArgb, 0.52f)))
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(colors = activeColors))
                .clickable(enabled = !isBusy, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            when {
                isBusy -> CircularProgressIndicator(
                    color = busySpinnerTint,
                    trackColor = accent.glow,
                    strokeWidth = 3.5.dp,
                    modifier = Modifier.size(36.dp)
                )
                isListening -> Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = strings.actionStop,
                    tint = accent.onPrimary,
                    modifier = Modifier.size(38.dp)
                )
                else -> Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = strings.actionDictate,
                    tint = accent.onPrimary,
                    modifier = Modifier.size(38.dp)
                )
            }
        }
    }
}
