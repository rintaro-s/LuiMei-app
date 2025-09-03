package com.nbks.lumimei.audio

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// Vosk によるネイティブ依存を排除した安全なスタブ実装
class WakeWordDetector(private val ctx: Context) {

    // 常にロードされていないとすることでネイティブライブラリのロードを回避
    fun isModelLoaded(): Boolean = false

    // とりあえずクラッシュしないために短時間待って false を返す
    suspend fun waitForWake(target: String): Boolean = withContext(Dispatchers.IO) {
        val wakeWord = target.trim().lowercase()
        Log.d("WakeWordDetector", "Stub waitForWake called for '$wakeWord' - native STT disabled")
        delay(500)
        false
    }
}
