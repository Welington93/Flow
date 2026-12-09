package com.welington.flow.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "flow_settings")

/**
 * Device-only settings (DataStore). API keys and OAuth client IDs are
 * typed by the user on the device and never committed to the repo.
 * Defaults match the hybrid APK (see apk/AI_SETUP.md and apk/GOOGLE_SETUP.md).
 */
class SettingsStore(context: Context) {
    private val store = context.dataStore

    companion object {
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val GOOGLE_CLIENT_ID = stringPreferencesKey("google_client_id")

        const val DEFAULT_GEMINI_MODEL = "gemini-3.8-flash"
        const val DEFAULT_AI_PROVIDER = "gemini"
        const val GOOGLE_CLIENT_ID_PLACEHOLDER =
            "YOUR_GOOGLE_OAUTH_CLIENT_ID.apps.googleusercontent.com"
    }

    val geminiApiKey: Flow<String> = store.data.map { it[GEMINI_API_KEY] ?: "" }
    val geminiModel: Flow<String> = store.data.map { it[GEMINI_MODEL] ?: DEFAULT_GEMINI_MODEL }
    val aiProvider: Flow<String> = store.data.map { it[AI_PROVIDER] ?: DEFAULT_AI_PROVIDER }
    val googleClientId: Flow<String> =
        store.data.map { it[GOOGLE_CLIENT_ID] ?: GOOGLE_CLIENT_ID_PLACEHOLDER }

    suspend fun setGeminiApiKey(key: String) {
        store.edit { it[GEMINI_API_KEY] = key }
    }

    suspend fun setGeminiModel(model: String) {
        store.edit { it[GEMINI_MODEL] = model }
    }

    suspend fun setAiProvider(provider: String) {
        store.edit { it[AI_PROVIDER] = provider }
    }

    suspend fun setGoogleClientId(clientId: String) {
        store.edit { it[GOOGLE_CLIENT_ID] = clientId }
    }
}
