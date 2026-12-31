package com.edvan.falat.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edvan.falat.data.AppStrings
import com.edvan.falat.data.SupportedLanguage
import com.edvan.falat.data.TranscriptEntry
import com.edvan.falat.ui.theme.FalaTAccent
import com.edvan.falat.ui.theme.FalaTColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    entries: List<TranscriptEntry>,
    historyEnabled: Boolean,
    strings: AppStrings,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onDelete: (String) -> Unit,
    onClearAll: () -> Unit
) {
    var confirmClear by remember { mutableStateOf(false) }
    val accent = FalaTAccent

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(strings.navHistory, style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = if (historyEnabled) strings.localOnly else strings.savingDisabled,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            if (entries.isNotEmpty()) {
                TextButton(onClick = { confirmClear = true }) {
                    Text(strings.clear, color = accent.primary)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (entries.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = FalaTColors.SurfaceCard),
                border = BorderStroke(1.dp, FalaTColors.BorderSubtle)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = accent.primary,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(strings.historyEmpty, style = MaterialTheme.typography.titleMedium)
                    Text(
                        strings.nothingSaved,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(entries, key = { it.id }) { item ->
                    HistoryCard(
                        entry = item,
                        strings = strings,
                        onCopy = { onCopy(item.text) },
                        onShare = { onShare(item.text) },
                        onDelete = { onDelete(item.id) }
                    )
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = FalaTColors.SurfaceCard,
            title = { Text(strings.clearHistoryDialogTitle) },
            text = { Text(strings.clearHistoryDialogBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        onClearAll()
                    }
                ) {
                    Text(strings.delete, color = accent.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(strings.cancel, color = FalaTColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun HistoryCard(
    entry: TranscriptEntry,
    strings: AppStrings,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }
    val timeStr = remember(entry.timestampMs) { formatter.format(Date(entry.timestampMs)) }
    val langTag = SupportedLanguage.fromCode(entry.languageCode).shortTag
    val accent = FalaTAccent

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = FalaTColors.SurfaceCard),
        border = BorderStroke(1.dp, FalaTColors.BorderSubtle)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(shape = RoundedCornerShape(999.dp), color = FalaTColors.SurfaceElevated) {
                        Text(
                            text = strings.sourceLabel(entry.source),
                            style = MaterialTheme.typography.labelMedium.copy(color = accent.primary),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(999.dp), color = FalaTColors.SurfaceElevated) {
                        Text(
                            text = langTag,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(text = timeStr, style = MaterialTheme.typography.labelMedium)
            }

            Spacer(modifier = Modifier.height(10.dp))

            SelectionContainer {
                Text(text = entry.text, style = MaterialTheme.typography.bodyLarge)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onCopy) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copyDesc, tint = accent.primary)
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Rounded.Share, contentDescription = strings.shareDesc, tint = FalaTColors.TextPrimary)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteDesc, tint = FalaTColors.TextSecondary)
                }
            }
        }
    }
}
