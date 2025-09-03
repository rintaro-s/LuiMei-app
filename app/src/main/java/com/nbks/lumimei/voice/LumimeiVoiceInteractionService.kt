package com.nbks.lumimei.voice

import android.content.Intent
import android.service.voice.VoiceInteractionService
import android.util.Log

class LumiMeiVoiceInteractionService : VoiceInteractionService() {

    companion object {
        private const val TAG = "LumiMeiVoiceService"
    }

    override fun onReady() {
        super.onReady()
        Log.d(TAG, "LumiMei Voice Service Ready - Registering as digital assistant")
    }


    override fun onLaunchVoiceAssistFromKeyguard() {
        Log.d(TAG, "Voice assist launched from keyguard")
        val intent = Intent(this, com.nbks.lumimei.MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("voice_trigger", true)
        }
        startActivity(intent)
    }
}