package com.welington.flow.ai

import com.welington.flow.data.ChatMessage
import com.welington.flow.data.FlowRepository
import com.welington.flow.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The Flow assistant. The real Muse cannot be embedded in the app, so the
 * assistant is Google Gemini (API key typed by the user on the device) with
 * a rule-based local assistant as fallback when there is no key, no
 * network, or the Gemini call fails.
 */
interface AssistantService {
    /** True when a Gemini API key is configured (online mode available). */
    val isOnline: StateFlow<Boolean>

    /** Replies to the user given the chat history and the game context text. */
    suspend fun reply(history: List<ChatMessage>, contextText: String): String
}

object AssistantFactory {

    fun create(settings: SettingsStore, repo: FlowRepository): AssistantService =
        HybridAssistant(settings, repo)

    private class HybridAssistant(
        private val settings: SettingsStore,
        repo: FlowRepository
    ) : AssistantService {

        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        private val local = LocalAssistant(repo)

        private val _isOnline = MutableStateFlow(false)
        override val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

        init {
            scope.launch {
                settings.geminiApiKey.collect { key ->
                    _isOnline.value = key.isNotBlank()
                }
            }
        }

        override suspend fun reply(history: List<ChatMessage>, contextText: String): String {
            val apiKey = settings.geminiApiKey.first()
            if (apiKey.isBlank()) return local.reply(history, contextText)
            val model = settings.geminiModel.first()
                .ifBlank { SettingsStore.DEFAULT_GEMINI_MODEL }
            return try {
                GeminiAssistant(apiKey, model).reply(history, contextText)
            } catch (_: Exception) {
                // No network, bad key, quota, bad response — fall back locally.
                local.reply(history, contextText)
            }
        }
    }
}
