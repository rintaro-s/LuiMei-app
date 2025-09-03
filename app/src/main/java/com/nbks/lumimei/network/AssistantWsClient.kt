package com.nbks.lumimei.network
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.serialization.kotlinx.json.json
import io.ktor.websocket.Frame
import io.ktor.websocket.readBytes
import io.ktor.websocket.readText
import io.ktor.websocket.send
import io.ktor.websocket.close


class AssistantWsClient(private val url: String) {
    sealed interface AssistantEvent {
        data class PartialText(val text: String) : AssistantEvent
        data class AudioChunk(val bytes: ByteArray) : AssistantEvent
        data class FinalText(val text: String) : AssistantEvent
        object End : AssistantEvent
    }


    suspend fun start(userText: String, onEvent: (AssistantEvent) -> Unit) = withContext(Dispatchers.IO) {
        HttpClient(OkHttp) {
            install(WebSockets)
            install(ContentNegotiation) { json() }
        }.use { client ->
            client.webSocket(urlString = url) {
                val startMsg = JSONObject()
                startMsg.put("type", "start")
                startMsg.put("userId", "user_001")
                startMsg.put("sessionId", "sess_${System.currentTimeMillis()}")
                startMsg.put("userText", userText)
                startMsg.put("options", JSONObject().put("voice", "meimei").put("format", "pcm_s16le").put("sampleRate", 24000))
                send(Frame.Text(startMsg.toString()))


                for (frame in incoming) {
                    when (frame) {
                        is Frame.Text -> {
                            val o = JSONObject(frame.readText())
                            when (o.getString("type")) {
                                "partial_text" -> onEvent(AssistantEvent.PartialText(o.getString("text")))
                                "final_text" -> onEvent(AssistantEvent.FinalText(o.getString("text")))
                                "end" -> { onEvent(AssistantEvent.End); close() }
                            }
                        }
                        is Frame.Binary -> {
                            onEvent(AssistantEvent.AudioChunk(frame.readBytes()))
                        }
                        else -> {}
                    }
                }
            }
        }
    }
}