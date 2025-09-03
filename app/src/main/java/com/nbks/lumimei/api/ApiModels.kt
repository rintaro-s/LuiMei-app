package com.nbks.lumimei.api

import kotlinx.serialization.Serializable

// 認証関連データクラス
@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
    val displayName: String,
    val personality: PersonalitySettings,
    val preferences: UserPreferences,
    val deviceInfo: DeviceInfo
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
    val deviceInfo: DeviceInfo
)

@Serializable
data class AuthResponse(
    val success: Boolean,
    val user: User? = null,
    val tokens: Tokens? = null,
    val error: String? = null,
    val message: String? = null
)

@Serializable
data class User(
    val userId: String,
    val email: String,
    val displayName: String,
    val personality: PersonalitySettings,
    val preferences: UserPreferences
)

@Serializable
data class Tokens(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long
)

// ユーザー設定
@Serializable
data class PersonalitySettings(
    val mode: String = "friendly",
    val voice: VoiceSettings = VoiceSettings(),
    val responseStyle: ResponseStyle = ResponseStyle()
)

@Serializable
data class VoiceSettings(
    val language: String = "ja-JP",
    val gender: String = "neutral"
)

@Serializable
data class ResponseStyle(
    val formality: String = "polite",
    val emoji: Boolean = true
)

@Serializable
data class UserPreferences(
    val theme: String = "auto",
    val language: String = "ja",
    val notifications: NotificationSettings = NotificationSettings()
)

@Serializable
data class NotificationSettings(
    val push: Boolean = true,
    val email: Boolean = true
)

// デバイス情報
@Serializable
data class DeviceInfo(
    val deviceId: String,
    val deviceName: String,
    val deviceType: String = "mobile",
    val platform: String = "android",
    val capabilities: DeviceCapabilities = DeviceCapabilities()
)

@Serializable
data class DeviceCapabilities(
    val hasCamera: Boolean = true,
    val hasMicrophone: Boolean = true,
    val hasSpeaker: Boolean = true,
    val supportsNotifications: Boolean = true
)

// チャット関連
@Serializable
data class MessageRequest(
    val userId: String,
    val messageType: String = "text",
    val content: String,
    val context: MessageContext = MessageContext(),
    val options: MessageOptions = MessageOptions()
)

@Serializable
data class MessageContext(
    val location: String? = null,
    val mood: String? = null,
    val timestamp: String? = null
)

@Serializable
data class MessageOptions(
    val includeActions: Boolean = true,
    val personalityMode: String = "friendly",
    val responseFormat: String = "text"
)

@Serializable
data class MessageResponse(
    val success: Boolean,
    val messageId: String? = null,
    val sessionId: String? = null,
    val response: AIResponse? = null,
    val metadata: ResponseMetadata? = null,
    val error: String? = null
)

@Serializable
data class AIResponse(
    val content: String,
    val type: String,
    val emotion: EmotionData? = null,
    val confidence: Double = 0.0,
    val actions: List<AIAction> = emptyList(),
    val suggestions: List<String> = emptyList()
)

@Serializable
data class EmotionData(
    val dominant: String,
    val confidence: Double
)

@Serializable
data class AIAction(
    val type: String,
    val data: Map<String, String> = emptyMap()
)

@Serializable
data class ResponseMetadata(
    val processingTime: Long,
    val modelUsed: String? = null,
    val timestamp: String
)

// 音声入力
@Serializable
data class VoiceInputRequest(
    val userId: String,
    val audioData: String,
    val format: String = "wav",
    val options: VoiceOptions = VoiceOptions()
)

@Serializable
data class VoiceOptions(
    val language: String = "ja-JP",
    val processAsMessage: Boolean = true
)

// 画像解析
@Serializable
data class VisionAnalyzeRequest(
    val userId: String,
    val imageData: String,
    val prompt: String? = null,
    val options: VisionOptions = VisionOptions()
)

@Serializable
data class VisionOptions(
    val detailLevel: String = "medium",
    val includeObjects: Boolean = true,
    val processAsMessage: Boolean = true
)

// エラーレスポンス
@Serializable
data class ErrorResponse(
    val success: Boolean = false,
    val error: String,
    val message: String? = null,
    val code: Int? = null,
    val details: List<ValidationError>? = null
)

@Serializable
data class ValidationError(
    val field: String,
    val message: String
)

// サーバー接続テスト
@Serializable
data class ServerStatusResponse(
    val success: Boolean,
    val status: String,
    val version: String? = null,
    val timestamp: String
)
