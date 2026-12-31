package com.edvan.falat.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.edvan.falat.data.AppLanguage
import com.edvan.falat.data.AppStrings
import com.edvan.falat.data.SpeechConfig
import com.edvan.falat.data.SupportedLanguage
import com.edvan.falat.system.ProcessMemoryReader
import com.edvan.falat.system.ProcessMemorySnapshot
import com.edvan.falat.ui.components.AccentColorSelectorSection
import com.edvan.falat.ui.components.HsvColorPickerDialog
import com.edvan.falat.ui.theme.AccentPreset
import com.edvan.falat.ui.theme.FalaTAccent
import com.edvan.falat.ui.theme.FalaTColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    config: SpeechConfig,
    strings: AppStrings,
    modelLoaded: Boolean,
    overlayPermissionGranted: Boolean,
    imeEnabled: Boolean,
    onSelectAccentPreset: (AccentPreset) -> Unit,
    onApplyCustomAccent: (Int) -> Unit,
    onSelectAppLanguage: (String) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onStyleCleanChanged: (Boolean) -> Unit,
    onVadAutoStopChanged: (Boolean) -> Unit,
    onVadSilenceMsChanged: (Int) -> Unit,
    onKeepInRamChanged: (Boolean) -> Unit,
    onToggleBubble: (Boolean) -> Unit,
    onOpenOverlayPermission: () -> Unit,
    onOpenImeSettings: () -> Unit,
    onShowImePicker: () -> Unit,
    onFixedNotifChanged: (Boolean) -> Unit,
    onFixedNotifDelayChanged: (Int) -> Unit,
    onHistoryLimitChanged: (Int) -> Unit,
    onClearHistory: () -> Unit,
    onOpenWebsite: () -> Unit
) {
    var showAppLangPicker by remember { mutableStateOf(false) }
    var showLangPicker by remember { mutableStateOf(false) }
    var showCustomColorPicker by remember { mutableStateOf(false) }
    var memorySnapshot by remember { mutableStateOf(ProcessMemorySnapshot(0, 0)) }
    val accent = FalaTAccent

    // Poll real process PSS/RSS off the main thread while Settings is visible and immediately upon RAM state flips
    LaunchedEffect(modelLoaded, config.keepModelInRam) {
        while (isActive) {
            memorySnapshot = ProcessMemoryReader.readSnapshot()
            delay(1500L)
        }
    }

    val activeAppLang = AppLanguage.fromCode(config.appLanguage)
    val activeLang = SupportedLanguage.fromCode(config.languageCode)
    val ramDisplay = if (memorySnapshot.displayMb > 0) "${memorySnapshot.displayMb} MB" else "..."
    val ramStatusLabel = if (modelLoaded) strings.modelInRam else strings.modelUnloaded

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(strings.settingsTitle, style = MaterialTheme.typography.headlineSmall)

        // Appearance: instant Accent Color switcher + launcher alias + HSV modal picker
        AccentColorSelectorSection(
            config = config,
            strings = strings,
            onSelectPreset = onSelectAccentPreset,
            onOpenCustomPicker = { showCustomColorPicker = true }
        )

        // Section 1: Voice Engine, App Language & Behavior
        SettingsSectionCard(strings.sectionSpeechEngine) {
            SettingClickableRow(
                title = strings.appLanguageTitle,
                subtitle = strings.appLanguageDisplayName(activeAppLang),
                onClick = { showAppLangPicker = true }
            )

            SettingClickableRow(
                title = strings.speechLanguageTitle,
                subtitle = "${activeLang.displayName(strings.locale)} (${activeLang.shortTag})",
                onClick = { showLangPicker = true }
            )

            SettingSwitchRow(
                title = strings.autoPunctuation,
                checked = config.transcriptStyleClean,
                onCheckedChange = onStyleCleanChanged
            )

            SettingSwitchRow(
                title = strings.stopOnSilence,
                checked = config.vadAutoStopEnabled,
                onCheckedChange = onVadAutoStopChanged
            )

            if (config.vadAutoStopEnabled) {
                Column(modifier = Modifier.padding(top = 2.dp)) {
                    val secText = "%.1f".format(config.vadSilenceMs / 1000.0)
                    Text(
                        text = "${strings.pauseLabelPrefix}: ${secText}s",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Slider(
                        value = config.vadSilenceMs.toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 100f).roundToInt() * 100).coerceIn(700, 3000)
                            onVadSilenceMsChanged(snapped)
                        },
                        valueRange = 700f..3000f,
                        colors = SliderDefaults.colors(
                            thumbColor = accent.primary,
                            activeTrackColor = accent.primary
                        )
                    )
                }
            }

            SettingSwitchRow(
                title = strings.keepInRam,
                subtitle = "RAM: $ramDisplay · $ramStatusLabel",
                checked = config.keepModelInRam,
                onCheckedChange = onKeepInRamChanged
            )
        }

        // Section 2: Smart Triggers
        SettingsSectionCard(strings.sectionShortcuts) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.RadioButtonChecked, null, tint = accent.primary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(strings.floatingBubble, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (overlayPermissionGranted) strings.overlayAuthorized else strings.permissionPending,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (overlayPermissionGranted) FalaTColors.EmeraldOk else FalaTColors.WarningAmber
                            )
                        )
                    }
                }
                Switch(
                    checked = config.floatingBubbleEnabled && overlayPermissionGranted,
                    onCheckedChange = onToggleBubble,
                    colors = accentSwitchColors()
                )
            }
            if (!overlayPermissionGranted) {
                OutlinedButton(
                    onClick = onOpenOverlayPermission,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, accent.primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.grantOverlay, color = accent.primary)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Keyboard, null, tint = accent.primary)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.voiceKeyboard, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (imeEnabled) strings.enabled else strings.disabled,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (imeEnabled) FalaTColors.EmeraldOk else FalaTColors.TextSecondary
                        )
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenImeSettings,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, FalaTColors.BorderSubtle)
                ) {
                    Text(strings.activate, color = FalaTColors.TextPrimary)
                }
                Button(
                    onClick = onShowImePicker,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.primary,
                        contentColor = accent.onPrimary
                    )
                ) {
                    Text(strings.select, fontWeight = FontWeight.SemiBold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.NotificationsActive, null, tint = accent.primary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(strings.fixedNotification, style = MaterialTheme.typography.titleMedium)
                }
                Switch(
                    checked = config.fixedNotificationEnabled,
                    onCheckedChange = onFixedNotifChanged,
                    colors = accentSwitchColors()
                )
            }
            if (config.fixedNotificationEnabled) {
                val delaySec = "%.2f".format(config.fixedNotificationDelayMs / 1000.0)
                Text("${strings.delayLabelPrefix}: ${delaySec}s", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = config.fixedNotificationDelayMs.toFloat(),
                    onValueChange = { raw ->
                        val snapped = ((raw / 250f).roundToInt() * 250).coerceIn(0, 2000)
                        onFixedNotifDelayChanged(snapped)
                    },
                    valueRange = 0f..2000f,
                    colors = SliderDefaults.colors(
                        thumbColor = accent.primary,
                        activeTrackColor = accent.primary
                    )
                )
            }
        }

        // Section 3: Privacy & Configurable History Limit
        SettingsSectionCard(strings.sectionPrivacyHistory) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = FalaTColors.SurfaceElevated
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Shield, null, tint = FalaTColors.EmeraldOk, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        strings.offlineNoInternet,
                        style = MaterialTheme.typography.bodyMedium.copy(color = FalaTColors.TextPrimary)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.historyLimitTitle, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (config.historyLimit == 0) strings.historyDisabledLabel else "${strings.historyUpToPrefix} ${config.historyLimit}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (config.historyLimit == 0) FalaTColors.TextSecondary else accent.primary
                        )
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpeechConfig.HISTORY_LIMIT_OPTIONS.forEach { option ->
                        val selected = config.historyLimit == option
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) accent.primary else FalaTColors.SurfaceElevated)
                                .clickable { onHistoryLimitChanged(option) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = option.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (selected) accent.onPrimary else Color.White,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onClearHistory,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, FalaTColors.BorderSubtle)
            ) {
                Text(strings.clearHistoryButton, color = FalaTColors.TextPrimary)
            }
        }

        // Compact minimal Credits + Model footer: strictly 2 clean rows (AI model + edvan.org)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = FalaTColors.SurfaceCard),
            border = BorderStroke(1.dp, FalaTColors.BorderSubtle)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = accent.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Cohere Transcribe 2.0 Nano",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = FalaTColors.TextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
                HorizontalDivider(color = FalaTColors.BorderSubtle, thickness = 1.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenWebsite() }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = accent.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "edvan.org",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = FalaTColors.TextPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = FalaTColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }

    if (showAppLangPicker) {
        AlertDialog(
            onDismissRequest = { showAppLangPicker = false },
            containerColor = FalaTColors.SurfaceCard,
            title = { Text(strings.appLanguageTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AppLanguage.entries.forEach { appLang ->
                        val selected = appLang.code == activeAppLang.code
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) accent.glow else Color.Transparent)
                                .clickable {
                                    onSelectAppLanguage(appLang.code)
                                    showAppLangPicker = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.appLanguageDisplayName(appLang),
                                color = if (selected) accent.primary else FalaTColors.TextPrimary,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                            Text(appLang.shortTag, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppLangPicker = false }) {
                    Text(strings.close, color = accent.primary)
                }
            }
        )
    }

    if (showLangPicker) {
        AlertDialog(
            onDismissRequest = { showLangPicker = false },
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
                                .background(if (selected) accent.glow else Color.Transparent)
                                .clickable {
                                    onSelectLanguage(lang.code)
                                    showLangPicker = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = lang.displayName(strings.locale),
                                color = if (selected) accent.primary else FalaTColors.TextPrimary,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                            Text(lang.shortTag, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLangPicker = false }) {
                    Text(strings.close, color = accent.primary)
                }
            }
        )
    }

    if (showCustomColorPicker) {
        HsvColorPickerDialog(
            initialArgb = accent.primaryArgb,
            strings = strings,
            onDismiss = { showCustomColorPicker = false },
            onApply = { pickedArgb ->
                onApplyCustomAccent(pickedArgb)
                showCustomColorPicker = false
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val accent = FalaTAccent
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = FalaTColors.SurfaceCard),
        border = BorderStroke(1.dp, FalaTColors.BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = accent.primary,
                    fontWeight = FontWeight.Bold
                )
            )
            content()
        }
    }
}

@Composable
private fun SettingClickableRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = accentSwitchColors()
        )
    }
}

@Composable
private fun accentSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = FalaTAccent.onPrimary,
    checkedTrackColor = FalaTAccent.primary,
    uncheckedThumbColor = FalaTColors.TextSecondary,
    uncheckedTrackColor = FalaTColors.SurfaceElevated
)
