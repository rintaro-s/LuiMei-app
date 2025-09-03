package com.nbks.lumimei

import android.app.Application
import android.util.Log
import com.nbks.lumimei.api.LumiMeiApiService
import com.nbks.lumimei.api.SocketIOManager
import com.nbks.lumimei.api.TokenManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

class LumiMeiApp : Application() {
    lateinit var tokenManager: TokenManager
    lateinit var apiService: LumiMeiApiService
    lateinit var socketIOManager: SocketIOManager

    override fun onCreate() {
        super.onCreate()

        // API サービス初期化
        tokenManager = TokenManager(this)
        apiService = LumiMeiApiService(this, tokenManager)
        socketIOManager = SocketIOManager(tokenManager)

        CoroutineScope(Dispatchers.IO).launch { ensureVoskModel() }

        Log.d("LumiMeiApp", "LumiMei OS Application initialized")
    }

    private fun ensureVoskModel() {
        try {
            val target = File(filesDir, "vosk-model-ja")
            if (target.exists() && target.listFiles()?.isNotEmpty() == true) {
                Log.d("LumimeiApp", "Vosk model already exists")
                return
            }

            val assetManager = assets
            try {
                assetManager.open("vosk-model-small-ja-0.22.zip").use { inputStream ->
                    ZipInputStream(inputStream).use { zipStream ->
                        var entry = zipStream.nextEntry
                        while (entry != null) {
                            val file = File(target, entry.name)
                            if (entry.isDirectory) {
                                file.mkdirs()
                            } else {
                                file.parentFile?.mkdirs()
                                FileOutputStream(file).use { output ->
                                    zipStream.copyTo(output)
                                }
                            }
                            zipStream.closeEntry()
                            entry = zipStream.nextEntry
                        }
                    }
                }
                Log.d("LumimeiApp", "Vosk model extracted successfully")
            } catch (e: Exception) {
                Log.w("LumimeiApp", "Failed to extract model from assets: ${e.message}")
                target.mkdirs()
                Log.w("LumimeiApp", "Created empty model directory for testing")
            }
        } catch (e: Exception) {
            Log.e("LumimeiApp", "Model setup failed: ${e.message}")
        }
    }
}
