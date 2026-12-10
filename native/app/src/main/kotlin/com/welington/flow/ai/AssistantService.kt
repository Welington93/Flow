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
            } catch (e: Exception) {
                // A chave está configurada, então o usuário espera a IA online:
                // diz o motivo em uma linha e só depois cai para a local.
                "${geminiFailureReason(e)}\n${local.reply(history, contextText)}"
            }
        }

        /** One short line naming why the Gemini call failed. */
        private fun geminiFailureReason(e: Exception): String {
            val msg = e.message.orEmpty()
            val lower = msg.lowercase()
            return when {
                "429" in msg -> "A IA online atingiu o limite de requisições. Tente de novo em instantes."
                "401" in msg || "403" in msg -> "A chave da IA foi recusada. Confira a chave salva."
                "400" in msg -> "A IA online recusou a chamada."
                "404" in msg -> "O modelo da IA não foi encontrado."
                "timeout" in lower -> "A IA online demorou demais para responder."
                "unable to resolve host" in lower || "no address associated" in lower -> "Sem internet agora."
                else -> "A IA online falhou agora."
            }
        }
    }
}
