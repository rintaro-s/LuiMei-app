package com.nbks.lumimei

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "lumimei_settings")

object Prefs {
    private val KEY_WAKE_WORD = stringPreferencesKey("wake_word")
    private val KEY_ASSISTANT_NAME = stringPreferencesKey("assistant_name")
    private val KEY_SERVER_URL = stringPreferencesKey("server_url")
    private val KEY_ACCESS_TOKEN = stringPreferencesKey("access_token")
    private val KEY_REFRESH_TOKEN = stringPreferencesKey("refresh_token")
    private val KEY_USER_ID = stringPreferencesKey("user_id")
    private val KEY_DEVICE_ID = stringPreferencesKey("device_id")

    private const val DEFAULT_WAKE = "ヘイ メイ" // WakeWord は初期でも許容
    private const val DEFAULT_NAME = "メイ"
    // サーバーURLは未設定を示すため空

    fun wakeWordFlow(ctx: Context): Flow<String> = ctx.dataStore.data.map { it[KEY_WAKE_WORD] ?: DEFAULT_WAKE }
    fun assistantNameFlow(ctx: Context): Flow<String> = ctx.dataStore.data.map { it[KEY_ASSISTANT_NAME] ?: DEFAULT_NAME }
    fun serverUrlFlow(ctx: Context): Flow<String> = ctx.dataStore.data.map { it[KEY_SERVER_URL] ?: "" }
    fun accessTokenFlow(ctx: Context): Flow<String> = ctx.dataStore.data.map { it[KEY_ACCESS_TOKEN] ?: "" }
    fun refreshTokenFlow(ctx: Context): Flow<String> = ctx.dataStore.data.map { it[KEY_REFRESH_TOKEN] ?: "" }
    fun userIdFlow(ctx: Context): Flow<String> = ctx.dataStore.data.map { it[KEY_USER_ID] ?: "" }

    suspend fun setWakeWord(ctx: Context, value: String) {
        ctx.dataStore.edit { it[KEY_WAKE_WORD] = value.trim().ifEmpty { DEFAULT_WAKE } }
    }
    suspend fun setAssistantName(ctx: Context, value: String) {
        ctx.dataStore.edit { it[KEY_ASSISTANT_NAME] = value.trim().ifEmpty { DEFAULT_NAME } }
    }
    suspend fun setServerUrl(ctx: Context, value: String) {
        ctx.dataStore.edit { it[KEY_SERVER_URL] = value.trim() }
    }
    suspend fun setTokens(ctx: Context, access: String, refresh: String) {
        ctx.dataStore.edit {
            it[KEY_ACCESS_TOKEN] = access
            it[KEY_REFRESH_TOKEN] = refresh
        }
    }
    suspend fun setUserId(ctx: Context, userId: String) {
        ctx.dataStore.edit { it[KEY_USER_ID] = userId }
    }
    suspend fun setDeviceId(ctx: Context, deviceId: String) {
        ctx.dataStore.edit { it[KEY_DEVICE_ID] = deviceId }
    }
    suspend fun clearAll(ctx: Context) {
        ctx.dataStore.edit { it.clear() }
    }

    suspend fun readWakeWord(ctx: Context): String = wakeWordFlow(ctx).first()
    suspend fun readAssistantName(ctx: Context): String = assistantNameFlow(ctx).first()
    suspend fun readServerUrl(ctx: Context): String = serverUrlFlow(ctx).first()
    suspend fun readAccessToken(ctx: Context): String = accessTokenFlow(ctx).first()

    suspend fun isConfigured(ctx: Context): Boolean {
        val url = readServerUrl(ctx)
        val token = readAccessToken(ctx)
        return url.isNotBlank() && token.isNotBlank()
    }
}
