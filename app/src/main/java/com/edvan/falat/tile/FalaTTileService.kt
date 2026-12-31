package com.edvan.falat.tile

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.app.PendingIntentCompat
import com.edvan.falat.MainActivity
import com.edvan.falat.FalaTApp
import com.edvan.falat.service.OverlayDictationService
import com.edvan.falat.system.ClipboardHelper

/** Quick Settings Tile toggling Floating Bubble or launching immediate offline dictation. */
class FalaTTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTileState()
    }

    override fun onClick() {
        super.onClick()
        if (ClipboardHelper.canDrawOverlays(this)) {
            val app = applicationContext as FalaTApp
            if (OverlayDictationService.isBubbleVisible) {
                OverlayDictationService.triggerTapDictation(this)
            } else {
                OverlayDictationService.showBubbleAndListen(this)
                app.coordinator.setBubbleEnabledPreference(true)
            }
            refreshTileState()
        } else {
            val intent = Intent(this, MainActivity::class.java).apply {
                action = MainActivity.ACTION_START_DICTATION
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            launchSafely(intent)
        }
    }

    private fun refreshTileState() {
        val tile = qsTile ?: return
        tile.state = if (OverlayDictationService.isBubbleVisible) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "FalaT"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (OverlayDictationService.isBubbleVisible) "Bolha ativa" else "Ditado offline"
        }
        tile.updateTile()
    }

    private fun launchSafely(intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntentCompat.getActivity(
                this,
                TILE_REQ_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT,
                false
            )
            if (pi != null) {
                startActivityAndCollapse(pi)
            }
        } else {
            launchLegacyPreApi34(intent)
        }
    }

    @android.annotation.SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    private fun launchLegacyPreApi34(intent: Intent) {
        startActivityAndCollapse(intent)
    }

    companion object {
        private const val TILE_REQ_CODE = 4201
    }
}
