package com.nbks.lumimei.api

import android.content.Context
import android.provider.Settings
import android.util.Log
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.auth.*
import io.ktor.client.plugins.auth.providers.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.logging.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import java.util.*

class LumiMeiApiService(
    private val context: Context,
    private val tokenManager: TokenManager
) {
    private var baseUrl: String = ""
    private var httpClient: HttpClient? = null

    companion object {
        private const val TAG = "LumiMeiApiService"
        private const val DEFAULT_TIMEOUT = 30000L
    }

    fun setServerUrl(url: String) {
        baseUrl = url.trimEnd('/')
        initializeHttpClient()
    }

    private fun initializeHttpClient() {
        httpClient?.close()

        httpClient = HttpClient(OkHttp) {
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                })
            }

            install(Logging) {
                logger = Logger.DEFAULT
                level = LogLevel.INFO
            }

            install(HttpTimeout) {
                requestTimeoutMillis = DEFAULT_TIMEOUT
                connectTimeoutMillis = DEFAULT_TIMEOUT
                socketTimeoutMillis = DEFAULT_TIMEOUT
            }

            install(Auth) {
                bearer {
                    loadTokens {
                        val accessToken = tokenManager.getAccessToken().first()
                        accessToken?.let {
                            BearerTokens(accessToken = it, refreshToken = "")
                        }
                    }

                    refreshTokens {
                        try {
                            val refreshToken = tokenManager.getRefreshToken().first()
                            if (refreshToken != null) {
                                val response = refreshAccessToken(refreshToken)
                                if (response.success && response.tokens != null) {
                                    tokenManager.saveTokens(
                                        response.tokens.accessToken,
                                        response.tokens.refreshToken
                                    )
                                    BearerTokens(
                                        accessToken = response.tokens.accessToken,
                                        refreshToken = response.tokens.refreshToken
                                    )
                                } else {
                                    null
                                }
                            } else {
                                null
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Token refresh failed", e)
                            null
                        }
                    }
                }
            }
        }
    }

    // サーバー接続テスト
    suspend fun testServerConnection(): Result<ServerStatusResponse> {
        return try {
            val client = HttpClient(OkHttp) {
                install(ContentNegotiation) {
                    json(Json { ignoreUnknownKeys = true })
                }
                install(HttpTimeout) {
                    requestTimeoutMillis = 10000L
                    connectTimeoutMillis = 10000L
                }
            }

            val response = client.get("$baseUrl/api/v1/status")
            client.close()

            if (response.status == HttpStatusCode.OK) {
                val serverStatus = response.body<ServerStatusResponse>()
                Result.success(serverStatus)
            } else {
                Result.failure(Exception("Server returned ${response.status}"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Server connection test failed", e)
            Result.failure(e)
        }
    }

    // ユーザー登録
    suspend fun register(
        email: String,
        password: String,
        displayName: String,
        personality: PersonalitySettings = PersonalitySettings(),
        preferences: UserPreferences = UserPreferences()
    ): Result<AuthResponse> {
        return try {
            val deviceInfo = getDeviceInfo()
            val request = RegisterRequest(
                email = email,
                password = password,
                displayName = displayName,
                personality = personality,
                preferences = preferences,
                deviceInfo = deviceInfo
            )

            val response = httpClient!!.post("$baseUrl/api/auth/register") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }

            val authResponse = response.body<AuthResponse>()
            if (authResponse.success && authResponse.tokens != null) {
                tokenManager.saveTokens(
                    authResponse.tokens.accessToken,
                    authResponse.tokens.refreshToken
                )
            }

            Result.success(authResponse)
        } catch (e: Exception) {
            Log.e(TAG, "Registration failed", e)
            Result.failure(e)
        }
    }

    // ログイン
    suspend fun login(email: String, password: String): Result<AuthResponse> {
        return try {
            val deviceInfo = getDeviceInfo()
            val request = LoginRequest(
                email = email,
                password = password,
                deviceInfo = deviceInfo
            )

            val response = httpClient!!.post("$baseUrl/api/auth/login") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }

            val authResponse = response.body<AuthResponse>()
            if (authResponse.success && authResponse.tokens != null) {
                tokenManager.saveTokens(
                    authResponse.tokens.accessToken,
                    authResponse.tokens.refreshToken
                )
            }

            Result.success(authResponse)
        } catch (e: Exception) {
            Log.e(TAG, "Login failed", e)
            Result.failure(e)
        }
    }

    // トークンリフレッシュ
    private suspend fun refreshAccessToken(refreshToken: String): AuthResponse {
        val response = httpClient!!.post("$baseUrl/api/auth/refresh") {
            contentType(ContentType.Application.Json)
            setBody(mapOf("refreshToken" to refreshToken))
        }
        return response.body<AuthResponse>()
    }

    // ログアウト
    suspend fun logout(): Result<Unit> {
        return try {
            val response = httpClient!!.post("$baseUrl/api/auth/logout")
            tokenManager.clearTokens()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Logout failed", e)
            tokenManager.clearTokens() // ローカルトークンは削除
            Result.failure(e)
        }
    }

    // メッセージ送信
    suspend fun sendMessage(
        userId: String,
        content: String,
        messageType: String = "text",
        context: MessageContext = MessageContext(),
        options: MessageOptions = MessageOptions()
    ): Result<MessageResponse> {
        return try {
            val request = MessageRequest(
                userId = userId,
                messageType = messageType,
                content = content,
                context = context,
                options = options
            )

            val response = httpClient!!.post("$baseUrl/api/v1/communication/message") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }

            val messageResponse = response.body<MessageResponse>()
            Result.success(messageResponse)
        } catch (e: Exception) {
            Log.e(TAG, "Send message failed", e)
            Result.failure(e)
        }
    }

    // 音声入力
    suspend fun sendVoiceInput(
        userId: String,
        audioData: String,
        format: String = "wav",
        options: VoiceOptions = VoiceOptions()
    ): Result<MessageResponse> {
        return try {
            val request = VoiceInputRequest(
                userId = userId,
                audioData = audioData,
                format = format,
                options = options
            )

            val response = httpClient!!.post("$baseUrl/api/v1/communication/voice/input") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }

            val messageResponse = response.body<MessageResponse>()
            Result.success(messageResponse)
        } catch (e: Exception) {
            Log.e(TAG, "Voice input failed", e)
            Result.failure(e)
        }
    }

    // 画像解析
    suspend fun analyzeImage(
        userId: String,
        imageData: String,
        prompt: String? = null,
        options: VisionOptions = VisionOptions()
    ): Result<MessageResponse> {
        return try {
            val request = VisionAnalyzeRequest(
                userId = userId,
                imageData = imageData,
                prompt = prompt,
                options = options
            )

            val response = httpClient!!.post("$baseUrl/api/v1/communication/vision/analyze") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }

            val messageResponse = response.body<MessageResponse>()
            Result.success(messageResponse)
        } catch (e: Exception) {
            Log.e(TAG, "Image analysis failed", e)
            Result.failure(e)
        }
    }

    // プロフィール取得
    suspend fun getProfile(): Result<User> {
        return try {
            val response = httpClient!!.get("$baseUrl/api/auth/profile")
            val user = response.body<User>()
            Result.success(user)
        } catch (e: Exception) {
            Log.e(TAG, "Get profile failed", e)
            Result.failure(e)
        }
    }

    private fun getDeviceInfo(): DeviceInfo {
        val deviceId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        ) ?: UUID.randomUUID().toString()

        val deviceName = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}"

        return DeviceInfo(
            deviceId = deviceId,
            deviceName = deviceName,
            deviceType = "mobile",
            platform = "android",
            capabilities = DeviceCapabilities(
                hasCamera = context.packageManager.hasSystemFeature("android.hardware.camera"),
                hasMicrophone = context.packageManager.hasSystemFeature("android.hardware.microphone"),
                hasSpeaker = true,
                supportsNotifications = true
            )
        )
    }

    fun close() {
        httpClient?.close()
    }
}
