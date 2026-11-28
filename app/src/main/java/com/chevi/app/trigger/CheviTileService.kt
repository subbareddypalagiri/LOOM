package com.chevi.app.trigger

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/**
 * Quick Settings tile ("Talk to Chevi") that opens the translucent assist trampoline
 * so Android 14 grants foreground microphone eligibility and collapses the shade.
 */
class CheviTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = "Talk to Chevi"
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, CheviAssistActivity::class.java)
            .putExtra(CheviAssistActivity.EXTRA_SOURCE, "qs_tile")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                301,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
