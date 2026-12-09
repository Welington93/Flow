package com.welington.flow.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "flow_settings")

/**
 * Device-only settings (DataStore). API keys are typed by the user on the
 * device and never committed to the repo. The Google OAuth client ID ships
 * with the Flow Web client as default (a client ID is a public identifier,
 * not a secret) and can still be changed on the device.
 * Defaults match the hybrid APK (see apk/AI_SETUP.md and apk/GOOGLE_SETUP.md).
 */
class SettingsStore(context: Context) {
    private val store = context.dataStore

    companion object {
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val GOOGLE_CLIENT_ID = stringPreferencesKey("google_client_id")
        /** APK-only hero choice (decision: extra heroes exist only in the APK). */
        val HERO_ID = stringPreferencesKey("hero_id")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        /** Work schedule (decision 18): 12×36 default, anchor 2026-12-06. */
        val WORK_ANCHOR_DATE = stringPreferencesKey("work_anchor_date")
        val WORK_PERIOD_HOURS = intPreferencesKey("work_period_hours")
        val WORK_HOURS = intPreferencesKey("work_hours")

        const val DEFAULT_GEMINI_MODEL = "gemini-3.8-flash"
        const val DEFAULT_AI_PROVIDER = "gemini"
        const val GOOGLE_CLIENT_ID_PLACEHOLDER =
            "YOUR_GOOGLE_OAUTH_CLIENT_ID.apps.googleusercontent.com"
        /** Flow Web OAuth client (Google Cloud project "Flow", flow-517222). */
        const val DEFAULT_GOOGLE_CLIENT_ID =
            "296472258730-7vtf6gvel0sm38aine203i70ph3v6aui.apps.googleusercontent.com"
    }

    val geminiApiKey: Flow<String> = store.data.map { it[GEMINI_API_KEY] ?: "" }
    val geminiModel: Flow<String> = store.data.map { it[GEMINI_MODEL] ?: DEFAULT_GEMINI_MODEL }
    val aiProvider: Flow<String> = store.data.map { it[AI_PROVIDER] ?: DEFAULT_AI_PROVIDER }
    val googleClientId: Flow<String> =
        store.data.map { it[GOOGLE_CLIENT_ID] ?: DEFAULT_GOOGLE_CLIENT_ID }

    val heroId: Flow<String> = store.data.map { it[HERO_ID] ?: Heroes.TRICKSTER.id }
    val darkMode: Flow<Boolean> = store.data.map { it[DARK_MODE] ?: false }
    val workAnchorDate: Flow<String> =
        store.data.map { it[WORK_ANCHOR_DATE] ?: GameRules.DEFAULT_WORK_ANCHOR_DATE }
    val workPeriodHours: Flow<Int> =
        store.data.map { it[WORK_PERIOD_HOURS] ?: GameRules.DEFAULT_WORK_PERIOD_HOURS }
    val workHours: Flow<Int> =
        store.data.map { it[WORK_HOURS] ?: GameRules.DEFAULT_WORK_HOURS }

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

    suspend fun setHeroId(heroId: String) {
        store.edit { it[HERO_ID] = heroId }
    }

    suspend fun setDarkMode(dark: Boolean) {
        store.edit { it[DARK_MODE] = dark }
    }

    suspend fun setWorkSchedule(anchorDate: String, periodHours: Int, workHours: Int) {
        store.edit {
            it[WORK_ANCHOR_DATE] = anchorDate
            it[WORK_PERIOD_HOURS] = periodHours
            it[WORK_HOURS] = workHours
        }
    }
}
