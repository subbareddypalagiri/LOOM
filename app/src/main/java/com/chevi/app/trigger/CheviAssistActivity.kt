package com.chevi.app.trigger

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.core.content.ContextCompat
import com.chevi.app.service.BudsService
import com.chevi.app.ui.MainActivity

/**
 * Translucent entry activity for ACTION_ASSIST, VOICE_COMMAND, Home Widget, and QS Tile.
 * Immediately starts BudsService listening (or opens MainActivity if mic permission is missing)
 * and finishes without staying in recents.
 */
class CheviAssistActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val source = intent?.getStringExtra(EXTRA_SOURCE) ?: (intent?.action ?: "assist")
        val hasMic = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            BudsService.startTalk(this, source)
        } else {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .putExtra(MainActivity.EXTRA_REQUEST_MIC, true),
            )
        }
        finish()
    }

    companion object {
        const val EXTRA_SOURCE = "trigger_source"
    }
}
