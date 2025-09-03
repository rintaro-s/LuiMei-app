package com.nbks.lumimei.api

import android.util.Log
import io.socket.client.IO
import io.socket.client.Socket
import io.socket.emitter.Emitter
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import org.json.JSONObject
import java.net.URI

class SocketIOManager(private val tokenManager: TokenManager) {
    private var socket: Socket? = null
    private var baseUrl: String = ""

    private val _aiResponses = Channel<MessageResponse>(Channel.UNLIMITED)
    val aiResponses: Flow<MessageResponse> = _aiResponses.receiveAsFlow()

    private val _deviceResponses = Channel<String>(Channel.UNLIMITED)
    val deviceResponses: Flow<String> = _deviceResponses.receiveAsFlow()

    private val _connectionStatus = Channel<Boolean>(Channel.UNLIMITED)
    val connectionStatus: Flow<Boolean> = _connectionStatus.receiveAsFlow()

    companion object {
        private const val TAG = "SocketIOManager"
    }

    fun setServerUrl(url: String) {
        baseUrl = url.trimEnd('/')
        disconnect()
    }

    suspend fun connect(userId: String): Boolean {
        return try {
            if (socket?.connected() == true) {
                disconnect()
            }

            val accessToken = tokenManager.getAccessToken().first()

            val opts = IO.Options().apply {
                query = "token=$accessToken"
                reconnection = true
                reconnectionDelay = 1000
                reconnectionAttempts = 5
                timeout = 10000
            }

            socket = IO.socket(URI.create(baseUrl), opts)

            setupEventListeners(userId)

            socket?.connect()

            // 接続待ち
            var connected = false
            var attempts = 0
            while (!connected && attempts < 50) { // 5秒待機
                kotlinx.coroutines.delay(100)
                connected = socket?.connected() ?: false
                attempts++
            }

            if (connected) {
                joinUserRoom(userId)
                _connectionStatus.trySend(true)
                Log.d(TAG, "Socket.IO connected successfully")
            } else {
                Log.e(TAG, "Socket.IO connection timeout")
                _connectionStatus.trySend(false)
            }

            connected
        } catch (e: Exception) {
            Log.e(TAG, "Socket.IO connection failed", e)
            _connectionStatus.trySend(false)
            false
        }
    }

    private fun setupEventListeners(userId: String) {
        socket?.apply {
            on(Socket.EVENT_CONNECT) {
                Log.d(TAG, "Socket connected")
                _connectionStatus.trySend(true)
            }

            on(Socket.EVENT_DISCONNECT) {
                Log.d(TAG, "Socket disconnected")
                _connectionStatus.trySend(false)
            }

            on(Socket.EVENT_CONNECT_ERROR) { args ->
                Log.e(TAG, "Socket connection error: ${args?.firstOrNull()}")
                _connectionStatus.trySend(false)
            }

            on("ai_response") { args ->
                try {
                    val responseJson = args.firstOrNull() as? JSONObject
                    responseJson?.let { json ->
                        val response = Json.decodeFromString<MessageResponse>(json.toString())
                        _aiResponses.trySend(response)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to parse AI response", e)
                }
            }

            on("device_response") { args ->
                try {
                    val responseJson = args.firstOrNull() as? JSONObject
                    responseJson?.let { json ->
                        _deviceResponses.trySend(json.toString())
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to parse device response", e)
                }
            }

            on("device_status_update") { args ->
                try {
                    val updateJson = args.firstOrNull() as? JSONObject
                    updateJson?.let { json ->
                        Log.d(TAG, "Device status update: $json")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to parse device status update", e)
                }
            }

            on("voice_response") { args ->
                try {
                    val responseJson = args.firstOrNull() as? JSONObject
                    responseJson?.let { json ->
                        val response = Json.decodeFromString<MessageResponse>(json.toString())
                        _aiResponses.trySend(response)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to parse voice response", e)
                }
            }
        }
    }

    private fun joinUserRoom(userId: String) {
        try {
            val roomData = JSONObject().apply {
                put("userId", userId)
            }
            socket?.emit("join_user_room", roomData)
            Log.d(TAG, "Joined user room for: $userId")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to join user room", e)
        }
    }

    fun sendChatMessage(
        userId: String,
        message: String,
        context: MessageContext = MessageContext(),
        options: MessageOptions = MessageOptions()
    ) {
        try {
            val messageData = JSONObject().apply {
                put("userId", userId)
                put("message", message)
                put("context", JSONObject(Json.encodeToString(context)))
                put("options", JSONObject(Json.encodeToString(options)))
            }
            socket?.emit("chat_message", messageData)
            Log.d(TAG, "Sent chat message: $message")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send chat message", e)
        }
    }

    fun startVoiceStream(userId: String, format: String = "wav", sampleRate: Int = 16000) {
        try {
            val streamData = JSONObject().apply {
                put("userId", userId)
                put("format", format)
                put("sampleRate", sampleRate)
            }
            socket?.emit("voice_stream_start", streamData)
            Log.d(TAG, "Started voice stream")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start voice stream", e)
        }
    }

    fun sendVoiceChunk(chunk: ByteArray) {
        try {
            val chunkData = JSONObject().apply {
                put("chunk", android.util.Base64.encodeToString(chunk, android.util.Base64.NO_WRAP))
            }
            socket?.emit("voice_chunk", chunkData)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send voice chunk", e)
        }
    }

    fun endVoiceStream() {
        try {
            socket?.emit("voice_stream_end")
            Log.d(TAG, "Ended voice stream")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to end voice stream", e)
        }
    }

    fun sendDeviceCommand(
        userId: String,
        deviceId: String,
        command: String,
        parameters: Map<String, Any> = emptyMap(),
        broadcastStatus: Boolean = true
    ) {
        try {
            val commandData = JSONObject().apply {
                put("userId", userId)
                put("deviceId", deviceId)
                put("command", command)
                put("parameters", JSONObject(parameters))
                put("broadcastStatus", broadcastStatus)
            }
            socket?.emit("device_command", commandData)
            Log.d(TAG, "Sent device command: $command to $deviceId")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send device command", e)
        }
    }

    fun disconnect() {
        try {
            socket?.disconnect()
            socket?.close()
            socket = null
            _connectionStatus.trySend(false)
            Log.d(TAG, "Socket.IO disconnected")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to disconnect Socket.IO", e)
        }
    }

    fun isConnected(): Boolean {
        return socket?.connected() ?: false
    }
}
