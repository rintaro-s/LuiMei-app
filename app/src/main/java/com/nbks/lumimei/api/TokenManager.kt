package com.nbks.lumimei.api

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "auth_tokens")

class TokenManager(private val context: Context) {
    companion object {
        private val ACCESS_TOKEN_KEY = stringPreferencesKey("access_token")
        private val REFRESH_TOKEN_KEY = stringPreferencesKey("refresh_token")
        private val USER_ID_KEY = stringPreferencesKey("user_id")
        private const val ENCRYPTED_PREFS_NAME = "lumimei_secure_prefs"
    }

    private val encryptedSharedPreferences by lazy {
        try {
            val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
            EncryptedSharedPreferences.create(
                ENCRYPTED_PREFS_NAME,
                masterKeyAlias,
                context,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {
            // Fallback to regular DataStore if encryption fails
            null
        }
    }

    suspend fun saveTokens(accessToken: String, refreshToken: String) {
        try {
            // 暗号化された SharedPreferences を優先使用
            encryptedSharedPreferences?.edit()?.apply {
                putString("access_token", accessToken)
                putString("refresh_token", refreshToken)
                apply()
            } ?: run {
                // Fallback to DataStore
                context.dataStore.edit { preferences ->
                    preferences[ACCESS_TOKEN_KEY] = accessToken
                    preferences[REFRESH_TOKEN_KEY] = refreshToken
                }
            }
        } catch (e: Exception) {
            // DataStore fallback
            context.dataStore.edit { preferences ->
                preferences[ACCESS_TOKEN_KEY] = accessToken
                preferences[REFRESH_TOKEN_KEY] = refreshToken
            }
        }
    }

    fun getAccessToken(): Flow<String?> {
        return try {
            encryptedSharedPreferences?.let { prefs ->
                kotlinx.coroutines.flow.flowOf(prefs.getString("access_token", null))
            } ?: context.dataStore.data.map { preferences ->
                preferences[ACCESS_TOKEN_KEY]
            }
        } catch (e: Exception) {
            context.dataStore.data.map { preferences ->
                preferences[ACCESS_TOKEN_KEY]
            }
        }
    }

    fun getRefreshToken(): Flow<String?> {
        return try {
            encryptedSharedPreferences?.let { prefs ->
                kotlinx.coroutines.flow.flowOf(prefs.getString("refresh_token", null))
            } ?: context.dataStore.data.map { preferences ->
                preferences[REFRESH_TOKEN_KEY]
            }
        } catch (e: Exception) {
            context.dataStore.data.map { preferences ->
                preferences[REFRESH_TOKEN_KEY]
            }
        }
    }

    suspend fun saveUserId(userId: String) {
        try {
            encryptedSharedPreferences?.edit()?.apply {
                putString("user_id", userId)
                apply()
            } ?: run {
                context.dataStore.edit { preferences ->
                    preferences[USER_ID_KEY] = userId
                }
            }
        } catch (e: Exception) {
            context.dataStore.edit { preferences ->
                preferences[USER_ID_KEY] = userId
            }
        }
    }

    fun getUserId(): Flow<String?> {
        return try {
            encryptedSharedPreferences?.let { prefs ->
                kotlinx.coroutines.flow.flowOf(prefs.getString("user_id", null))
            } ?: context.dataStore.data.map { preferences ->
                preferences[USER_ID_KEY]
            }
        } catch (e: Exception) {
            context.dataStore.data.map { preferences ->
                preferences[USER_ID_KEY]
            }
        }
    }

    suspend fun clearTokens() {
        try {
            encryptedSharedPreferences?.edit()?.apply {
                remove("access_token")
                remove("refresh_token")
                remove("user_id")
                apply()
            } ?: run {
                context.dataStore.edit { preferences ->
                    preferences.clear()
                }
            }
        } catch (e: Exception) {
            context.dataStore.edit { preferences ->
                preferences.clear()
            }
        }
    }

    suspend fun hasValidTokens(): Boolean {
        return try {
            val accessToken = getAccessToken().first()
            accessToken != null && accessToken.isNotEmpty()
        } catch (e: Exception) {
            false
        }
    }
}
