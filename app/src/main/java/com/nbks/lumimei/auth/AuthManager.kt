package com.nbks.lumimei.auth

import android.content.Context
import android.util.Log
import com.nbks.lumimei.Prefs
import com.nbks.lumimei.network.ApiClient
import org.json.JSONObject
import java.util.UUID

object AuthManager {

    suspend fun generateDeviceId(context: Context): String {
        val deviceId = "device_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        Prefs.setDeviceId(context, deviceId)
        return deviceId
    }

    suspend fun registerUser(
        context: Context,
        serverUrl: String,
        email: String,
        password: String,
        displayName: String
    ): AuthResult {
        try {
            val deviceId = generateDeviceId(context)
            val deviceInfo = JSONObject().apply {
                put("deviceId", deviceId)
                put("deviceName", android.os.Build.MODEL)
                put("deviceType", "mobile")
                put("platform", "android")
                put("capabilities", JSONObject().apply {
                    put("hasCamera", true)
                    put("hasMicrophone", true)
                    put("hasSpeaker", true)
                    put("supportsNotifications", true)
                })
            }

            val requestBody = JSONObject().apply {
                put("email", email)
                put("password", password)
                put("displayName", displayName)
                put("personality", JSONObject().apply {
                    put("mode", "friendly")
                    put("voice", JSONObject().apply {
                        put("language", "ja-JP")
                        put("gender", "neutral")
                    })
                    put("responseStyle", JSONObject().apply {
                        put("formality", "polite")
                        put("emoji", true)
                    })
                })
                put("preferences", JSONObject().apply {
                    put("theme", "auto")
                    put("language", "ja")
                    put("notifications", JSONObject().apply {
                        put("push", true)
                        put("email", true)
                    })
                })
                put("deviceInfo", deviceInfo)
            }

            val response = ApiClient.register(serverUrl, requestBody)
            return if (response != null && response.optBoolean("success", false)) {
                val tokens = response.optJSONObject("tokens")
                val accessToken = tokens?.optString("accessToken") ?: ""
                val refreshToken = tokens?.optString("refreshToken") ?: ""
                val userId = response.optString("userId", "")

                if (accessToken.isNotEmpty() && userId.isNotEmpty()) {
                    Prefs.setTokens(context, accessToken, refreshToken)
                    Prefs.setUserId(context, userId)
                    Prefs.setServerUrl(context, serverUrl)
                    AuthResult.Success(userId)
                } else {
                    AuthResult.Error("Invalid response format")
                }
            } else {
                val error = response?.optString("message") ?: "Registration failed"
                AuthResult.Error(error)
            }
        } catch (e: Exception) {
            Log.e("AuthManager", "Registration error", e)
            return AuthResult.Error("Network error: ${e.message}")
        }
    }

    suspend fun loginUser(
        context: Context,
        serverUrl: String,
        email: String,
        password: String
    ): AuthResult {
        try {
            val deviceId = Prefs.readServerUrl(context).ifEmpty { generateDeviceId(context) }
            val deviceInfo = JSONObject().apply {
                put("deviceId", deviceId)
                put("deviceName", android.os.Build.MODEL)
            }

            val requestBody = JSONObject().apply {
                put("email", email)
                put("password", password)
                put("deviceInfo", deviceInfo)
            }

            val response = ApiClient.login(serverUrl, requestBody)
            return if (response != null && response.optBoolean("success", false)) {
                val tokens = response.optJSONObject("tokens")
                val accessToken = tokens?.optString("accessToken") ?: ""
                val refreshToken = tokens?.optString("refreshToken") ?: ""
                val userId = response.optString("userId", "")

                if (accessToken.isNotEmpty() && userId.isNotEmpty()) {
                    Prefs.setTokens(context, accessToken, refreshToken)
                    Prefs.setUserId(context, userId)
                    Prefs.setServerUrl(context, serverUrl)
                    AuthResult.Success(userId)
                } else {
                    AuthResult.Error("Invalid response format")
                }
            } else {
                val error = response?.optString("message") ?: "Login failed"
                AuthResult.Error(error)
            }
        } catch (e: Exception) {
            Log.e("AuthManager", "Login error", e)
            return AuthResult.Error("Network error: ${e.message}")
        }
    }

    suspend fun logout(context: Context) {
        Prefs.clearAll(context)
    }
}

sealed class AuthResult {
    data class Success(val userId: String) : AuthResult()
    data class Error(val message: String) : AuthResult()
}
