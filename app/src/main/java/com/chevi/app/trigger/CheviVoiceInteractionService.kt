package com.chevi.app.trigger

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import androidx.core.content.ContextCompat
import com.chevi.app.diagnostics.CheviLogger
import com.chevi.app.service.BudsService

/**
 * Allows Chevi to be chosen as the phone's Default Digital Assistant app so
 * earbud long-press or power-button hold triggers Chevi hands-free.
 */
class CheviVoiceInteractionService : VoiceInteractionService() {
    override fun onReady() {
        super.onReady()
        CheviLogger.i("VoiceAssist", "CheviVoiceInteractionService ready")
    }
}

class CheviVoiceInteractionSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession = CheviVoiceInteractionSession(this)
}

class CheviVoiceInteractionSession(context: Context) : VoiceInteractionSession(context) {
    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        CheviLogger.i("VoiceAssist", "Assistant session triggered (flags=$showFlags)")
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            BudsService.startTalk(context, "digital_assistant")
        }
        finish()
    }
}
