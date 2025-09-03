package com.nbks.lumimei

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import android.util.Log
import com.nbks.lumimei.service.AssistantService
import com.nbks.lumimei.ui.LumiMeiApp

class MainActivity : ComponentActivity() {
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms.all { it.value }
        if (granted) {
            Log.d("MainActivity", "All permissions granted")
        } else {
            Log.w("MainActivity", "Some permissions denied: $perms")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestPermissionLauncher.launch(arrayOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.POST_NOTIFICATIONS,
            Manifest.permission.CAMERA
        ))

        val isVoiceTrigger = intent.getBooleanExtra("voice_trigger", false)
        if (isVoiceTrigger) {
            Log.d("MainActivity", "Triggered by system voice assistant")
            val triggerIntent = Intent(this, AssistantService::class.java).apply {
                action = AssistantService.ACTION_TRIGGER_CONVERSATION
            }
            startService(triggerIntent)
        }

        setContent {
            LumiMeiApp()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)

        val isVoiceTrigger = intent.getBooleanExtra("voice_trigger", false)
        if (isVoiceTrigger) {
            Log.d("MainActivity", "New voice trigger intent received")
            val triggerIntent = Intent(this, AssistantService::class.java).apply {
                action = AssistantService.ACTION_TRIGGER_CONVERSATION
            }
            startService(triggerIntent)
        }
    }
}