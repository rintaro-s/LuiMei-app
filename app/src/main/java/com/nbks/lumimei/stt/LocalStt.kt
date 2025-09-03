package com.nbks.lumimei.stt

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import org.vosk.android.StorageService
import java.io.File

// ネイティブ依存を避ける簡易 STT スタブ
class LocalStt(private val context: Context) {

    companion object {
        private const val TAG = "LocalStt"
        private const val SAMPLE_RATE = 16000
    }

    private var model: Model? = null
    private var recognizer: Recognizer? = null
    private var speechService: SpeechService? = null
    private var isListening = false
    private var currentResult = ""

    private val recognitionListener = object : RecognitionListener {
        override fun onPartialResult(hypothesis: String) {
            Log.d(TAG, "Partial result: $hypothesis")
        }

        override fun onResult(hypothesis: String) {
            Log.d(TAG, "Final result: $hypothesis")
            currentResult = hypothesis
            stopListening()
        }

        override fun onFinalResult(hypothesis: String) {
            Log.d(TAG, "Final result: $hypothesis")
            currentResult = hypothesis
        }

        override fun onError(exception: Exception) {
            Log.e(TAG, "Recognition error", exception)
            stopListening()
        }

        override fun onTimeout() {
            Log.d(TAG, "Recognition timeout")
            stopListening()
        }
    }

    init {
        initializeModel()
    }

    private fun initializeModel() {
        try {
            StorageService.unpack(
                context,
                "vosk-model-small-ja-0.22",
                "model",
                { model ->
                    this.model = model
                    recognizer = Recognizer(model, SAMPLE_RATE.toFloat())
                    Log.d(TAG, "Vosk model initialized successfully")
                },
                { exception ->
                    Log.e(TAG, "Failed to initialize Vosk model", exception)
                    // フォールバック: 内蔵モデルを使用
                    initializeFallbackModel()
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error during model initialization", e)
            initializeFallbackModel()
        }
    }

    private fun initializeFallbackModel() {
        try {
            val modelPath = File(context.filesDir, "vosk-model-ja")
            if (modelPath.exists()) {
                model = Model(modelPath.absolutePath)
                recognizer = Recognizer(model, SAMPLE_RATE.toFloat())
                Log.d(TAG, "Fallback model initialized")
            } else {
                Log.w(TAG, "No model available, STT will use dummy responses")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Fallback model initialization failed", e)
        }
    }

    suspend fun startListening(): String = withContext(Dispatchers.IO) {
        if (isListening) {
            Log.w(TAG, "Already listening")
            return@withContext currentResult
        }

        try {
            if (recognizer == null) {
                Log.w(TAG, "No recognizer available, returning dummy response")
                delay(1000) // シミュレート
                return@withContext "こんにちは、LumiMei です"
            }

            isListening = true
            currentResult = ""

            speechService = SpeechService(recognizer, SAMPLE_RATE.toFloat())
            speechService?.startListening(recognitionListener)

            Log.d(TAG, "Started voice recognition")

            // 最大10秒間待機
            var waitTime = 0
            while (isListening && waitTime < 10000) {
                delay(100)
                waitTime += 100
            }

            if (currentResult.isEmpty()) {
                currentResult = "音声が認識できませんでした"
            }

            return@withContext currentResult

        } catch (e: SecurityException) {
            Log.e(TAG, "Microphone permission denied", e)
            return@withContext "マイクの権限が必要です"
        } catch (e: Exception) {
            Log.e(TAG, "Voice recognition error", e)
            return@withContext "音声認識エラーが発生しました"
        } finally {
            stopListening()
        }
    }

    fun stopListening() {
        if (!isListening) return

        try {
            isListening = false
            speechService?.stop()
            speechService = null
            Log.d(TAG, "Stopped voice recognition")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping voice recognition", e)
        }
    }

    suspend fun captureOnce(): String? = withContext(Dispatchers.IO) {
        Log.d(TAG, "Capturing voice input once")
        return@withContext startListening()
    }

    fun cleanup() {
        try {
            stopListening()
            recognizer?.close()
            model?.close()
            Log.d(TAG, "STT resources cleaned up")
        } catch (e: Exception) {
            Log.e(TAG, "Error during cleanup", e)
        }
    }

    fun isModelReady(): Boolean {
        return model != null && recognizer != null
    }
}