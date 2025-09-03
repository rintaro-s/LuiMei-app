package com.nbks.lumimei.voice

import android.content.Intent
import android.os.Bundle
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import android.util.Log
import com.nbks.lumimei.MainActivity
import com.nbks.lumimei.service.AssistantService

class LumiMeiVoiceInteractionSessionService : VoiceInteractionSessionService() {

    companion object {
        private const val TAG = "LumiMeiVoiceSession"
    }

    override fun onNewSession(args: Bundle?): VoiceInteractionSession {
        return LumiMeiVoiceSession(this)
    }

    inner class LumiMeiVoiceSession(private val service: VoiceInteractionSessionService) : VoiceInteractionSession(service) {

        override fun onShow(args: Bundle?, showFlags: Int) {
            super.onShow(args, showFlags)
            Log.d(TAG, "Voice interaction session shown")

            // メインアプリを起動
            val intent = Intent(service, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra("voice_trigger", true)
            }
            service.startActivity(intent)

            // アシスタントサービスを開始
            val serviceIntent = Intent(service, AssistantService::class.java).apply {
                action = AssistantService.ACTION_TRIGGER_CONVERSATION
                putExtra("voice_session", true)
            }
            service.startService(serviceIntent)
        }

        override fun onHide() {
            super.onHide()
            Log.d(TAG, "Voice interaction session hidden")
        }
    }
}
