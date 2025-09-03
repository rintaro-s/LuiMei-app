package com.nbks.lumimei.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.nbks.lumimei.LumiMeiApp
import com.nbks.lumimei.MainActivity
import com.nbks.lumimei.R
import com.nbks.lumimei.stt.LocalStt
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

class AssistantService : Service() {

    companion object {
        const val ACTION_TRIGGER_CONVERSATION = "com.nbks.lumimei.action.TRIGGER_CONV"
        const val ACTION_START_LISTENING = "com.nbks.lumimei.action.START_LISTENING"
        const val ACTION_STOP_LISTENING = "com.nbks.lumimei.action.STOP_LISTENING"
        private const val TAG = "AssistantService"
        private const val NOTIFICATION_ID = 1234
    }

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var isListening = false
    private var localStt: LocalStt? = null
    private val app: LumiMeiApp by lazy { applicationContext as LumiMeiApp }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "AssistantService created")

        val notification = createNotification()
        startForeground(NOTIFICATION_ID, notification)

        // STT初期化
        initializeStt()

        Log.d(TAG, "Service started and ready for voice commands")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TRIGGER_CONVERSATION -> {
                Log.d(TAG, "Triggering conversation")
                triggerConversation(intent)
            }
            ACTION_START_LISTENING -> {
                Log.d(TAG, "Starting voice listening")
                startListening()
            }
            ACTION_STOP_LISTENING -> {
                Log.d(TAG, "Stopping voice listening")
                stopListening()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotification(): Notification {
        val channelId = "lumimei_assistant"
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        if (notificationManager.getNotificationChannel(channelId) == null) {
            val channel = NotificationChannel(
                channelId,
                "LumiMei アシスタント",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "LumiMei の音声アシスタント機能"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("LumiMei OS")
            .setContentText("音声アシスタント待機中")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .build()
    }

    private fun initializeStt() {
        scope.launch {
            try {
                localStt = LocalStt(this@AssistantService)
                Log.d(TAG, "STT initialized successfully")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to initialize STT", e)
            }
        }
    }

    private fun triggerConversation(intent: Intent) {
        scope.launch {
            try {
                val isVoiceSession = intent.getBooleanExtra("voice_session", false)
                val isAssistTrigger = intent.getBooleanExtra("assist_trigger", false)

                Log.d(TAG, "Starting conversation - voice: $isVoiceSession, assist: $isAssistTrigger")

                // ユーザーIDを取得
                val userId = app.tokenManager.getUserId().first()
                if (userId == null) {
                    Log.w(TAG, "No user logged in, cannot start conversation")
                    return@launch
                }

                // Socket.IO接続を確認
                if (!app.socketIOManager.isConnected()) {
                    val connected = app.socketIOManager.connect(userId)
                    if (!connected) {
                        Log.w(TAG, "Failed to connect to server")
                        return@launch
                    }
                }

                if (isVoiceSession) {
                    startListening()
                } else {
                    // メインアプリを前面に表示
                    val mainIntent = Intent(this@AssistantService, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        putExtra("voice_trigger", true)
                    }
                    startActivity(mainIntent)
                }

            } catch (e: Exception) {
                Log.e(TAG, "Error triggering conversation", e)
            }
        }
    }

    private fun startListening() {
        if (isListening) {
            Log.d(TAG, "Already listening")
            return
        }

        scope.launch {
            try {
                isListening = true
                updateNotification("音声認識中...")

                localStt?.let { stt ->
                    val result = stt.startListening()
                    if (result.isNotEmpty()) {
                        Log.d(TAG, "Voice recognized: $result")

                        // 認識した音声をサーバーに送信
                        val userId = app.tokenManager.getUserId().first()
                        if (userId != null) {
                            sendVoiceToServer(userId, result)
                        }
                    }
                }

            } catch (e: Exception) {
                Log.e(TAG, "Error in voice listening", e)
            } finally {
                isListening = false
                updateNotification("音声アシスタント待機中")
            }
        }
    }

    private fun stopListening() {
        if (!isListening) return

        scope.launch {
            try {
                localStt?.stopListening()
                isListening = false
                updateNotification("音声アシスタント待機中")
                Log.d(TAG, "Voice listening stopped")
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping voice listening", e)
            }
        }
    }

    private suspend fun sendVoiceToServer(userId: String, text: String) {
        try {
            if (app.socketIOManager.isConnected()) {
                // Socket.IO経由でリアルタイム送信
                app.socketIOManager.sendChatMessage(
                    userId = userId,
                    message = text,
                    context = com.nbks.lumimei.api.MessageContext(),
                    options = com.nbks.lumimei.api.MessageOptions()
                )
                Log.d(TAG, "Voice message sent via Socket.IO: $text")
            } else {
                // HTTP APIフォールバック
                val result = app.apiService.sendMessage(
                    userId = userId,
                    content = text,
                    messageType = "voice",
                    context = com.nbks.lumimei.api.MessageContext(),
                    options = com.nbks.lumimei.api.MessageOptions()
                )

                if (result.isSuccess) {
                    Log.d(TAG, "Voice message sent via HTTP: $text")
                } else {
                    Log.e(TAG, "Failed to send voice message: ${result.exceptionOrNull()?.message}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error sending voice to server", e)
        }
    }

    private fun updateNotification(text: String) {
        val notification = NotificationCompat.Builder(this, "lumimei_assistant")
            .setContentTitle("LumiMei OS")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()

        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
        localStt?.cleanup()
        Log.d(TAG, "AssistantService destroyed")
    }
}