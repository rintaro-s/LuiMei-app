package com.nbks.lumimei.network

import io.ktor.client.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.json.Json
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

object ApiClient {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val client by lazy {
        HttpClient(OkHttp) {
            install(ContentNegotiation) { json(json) }
        }
    }

    suspend fun pingStatus(baseUrl: String): Boolean = withContext(Dispatchers.IO) {
        val url = baseUrl.trimEnd('/') + "/api/v1/status"
        try {
            val resp = client.get(url)
            resp.status.isSuccess()
        } catch (e: Exception) { false }
    }

    suspend fun register(baseUrl: String, body: JSONObject): JSONObject? = withContext(Dispatchers.IO) {
        val url = baseUrl.trimEnd('/') + "/api/auth/register"
        try {
            val resp = client.post(url) {
                contentType(ContentType.Application.Json)
                setBody(body.toString())
            }
            if (resp.status.isSuccess()) JSONObject(resp.bodyAsText()) else null
        } catch (e: Exception) { null }
    }

    suspend fun login(baseUrl: String, body: JSONObject): JSONObject? = withContext(Dispatchers.IO) {
        val url = baseUrl.trimEnd('/') + "/api/auth/login"
        try {
            val resp = client.post(url) {
                contentType(ContentType.Application.Json)
                setBody(body.toString())
            }
            if (resp.status.isSuccess()) JSONObject(resp.bodyAsText()) else null
        } catch (e: Exception) { null }
    }

    suspend fun sendMessage(
        baseUrl: String,
        accessToken: String,
        userId: String,
        message: String,
        context: JSONObject = JSONObject()
    ): JSONObject? = withContext(Dispatchers.IO) {
        val url = baseUrl.trimEnd('/') + "/api/v1/communication/message"
        try {
            val body = JSONObject().apply {
                put("userId", userId)
                put("messageType", "text")
                put("message", message)
                put("context", context)
                put("options", JSONObject().apply {
                    put("includeActions", true)
                    put("personalityMode", "friendly")
                })
            }

            val resp = client.post(url) {
                contentType(ContentType.Application.Json)
                header("Authorization", "Bearer $accessToken")
                setBody(body.toString())
            }
            if (resp.status.isSuccess()) JSONObject(resp.bodyAsText()) else null
        } catch (e: Exception) { null }
    }

    suspend fun getDevices(
        baseUrl: String,
        accessToken: String,
        userId: String
    ): JSONObject? = withContext(Dispatchers.IO) {
        val url = baseUrl.trimEnd('/') + "/api/v1/devices/list"
        try {
            val resp = client.get(url) {
                header("Authorization", "Bearer $accessToken")
                parameter("userId", userId)
            }
            if (resp.status.isSuccess()) JSONObject(resp.bodyAsText()) else null
        } catch (e: Exception) { null }
    }

    suspend fun analyzeImage(
        baseUrl: String,
        accessToken: String,
        userId: String,
        imageData: String,
        prompt: String = "この画像について説明してください"
    ): JSONObject? = withContext(Dispatchers.IO) {
        val url = baseUrl.trimEnd('/') + "/api/v1/communication/vision/analyze"
        try {
            val body = JSONObject().apply {
                put("userId", userId)
                put("imageData", imageData)
                put("prompt", prompt)
                put("options", JSONObject().apply {
                    put("detailLevel", "medium")
                    put("includeObjects", true)
                    put("processAsMessage", true)
                })
            }

            val resp = client.post(url) {
                contentType(ContentType.Application.Json)
                header("Authorization", "Bearer $accessToken")
                setBody(body.toString())
            }
            if (resp.status.isSuccess()) JSONObject(resp.bodyAsText()) else null
        } catch (e: Exception) { null }
    }
}
