package com.nbks.lumimei

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Date

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val timestamp: Date = Date(),
    val metadata: Map<String, Any> = emptyMap()
)

data class DeviceInfo(
    val id: String,
    val name: String,
    val type: String,
    val isOnline: Boolean,
    val capabilities: List<String>
)

object AppEventBus {
    private val _recognizedText = MutableStateFlow("")
    val recognizedText: StateFlow<String> = _recognizedText

    fun updateRecognizedText(text: String) {
        _recognizedText.value = text
    }

    private val _assistantResponse = MutableStateFlow("")
    val assistantResponse: StateFlow<String> = _assistantResponse

    fun updateAssistantResponse(text: String) {
        _assistantResponse.value = text
    }

    private val _conversationActive = MutableStateFlow(false)
    val conversationActive: StateFlow<Boolean> = _conversationActive

    fun setConversationActive(active: Boolean) {
        _conversationActive.value = active
    }

    // チャット履歴管理
    private val _chatHistory = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatHistory: StateFlow<List<ChatMessage>> = _chatHistory

    fun addChatMessage(message: ChatMessage) {
        _chatHistory.value = _chatHistory.value + message
    }

    fun clearChatHistory() {
        _chatHistory.value = emptyList()
    }

    // 現在の感情・状況
    private val _emotionalState = MutableStateFlow("neutral")
    val emotionalState: StateFlow<String> = _emotionalState

    fun updateEmotionalState(state: String) {
        _emotionalState.value = state
    }

    // デバイス一覧
    private val _connectedDevices = MutableStateFlow<List<DeviceInfo>>(emptyList())
    val connectedDevices: StateFlow<List<DeviceInfo>> = _connectedDevices

    fun updateConnectedDevices(devices: List<DeviceInfo>) {
        _connectedDevices.value = devices
    }

    // 画像解析状態
    private val _isAnalyzingImage = MutableStateFlow(false)
    val isAnalyzingImage: StateFlow<Boolean> = _isAnalyzingImage

    fun setImageAnalyzing(analyzing: Boolean) {
        _isAnalyzingImage.value = analyzing
    }

    fun resetConversation() {
        _recognizedText.value = ""
        _assistantResponse.value = ""
    }

    // 新しい会話として履歴に追加
    fun commitCurrentConversation() {
        if (_recognizedText.value.isNotBlank()) {
            addChatMessage(ChatMessage(text = _recognizedText.value, isUser = true))
        }
        if (_assistantResponse.value.isNotBlank()) {
            addChatMessage(ChatMessage(text = _assistantResponse.value, isUser = false))
        }
        resetConversation()
    }
}