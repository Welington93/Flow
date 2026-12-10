package com.welington.flow.ai

import com.welington.flow.data.ChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Gemini assistant via the Google Generative Language REST API.
 *
 * The API key is typed by the user on the device and passed in here — it is
 * never hard-coded. The key goes in the `x-goog-api-key` header only (the
 * documented way for the new `AQ.` auth keys; never also in the URL).
 * Any failure (network, HTTP error, malformed response) throws, so the
 * caller ([AssistantService]) can say why and fall back to the local
 * rule-based assistant.
 */
class GeminiAssistant(
    private val apiKey: String,
    private val model: String
) {

    companion object {
        private const val BASE_URL = "https://generativelanguage.googleapis.com"
        private val SYSTEM_INSTRUCTION = """
            Você é a Muse, assistente do jogo Flow, um RPG da vida real do jogador.
            Ele é o Capitão e você o ajuda com missões, energia, rotina e organização
            das áreas da vida (Inglês, Espiritual, Movimento, Social, Trabalho).
            Responda sempre em português, de forma curta e direta, com no máximo
            2 ou 3 frases curtas, como um companheiro de jornada. Não invente
            eventos, missões ou números: use apenas o contexto enviado.
            Se o jogador pedir algo fora do jogo (como lançar um gasto), explique
            em uma frase que isso é feito na tela de Ouro.
        """.trimIndent()
    }

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun reply(history: List<ChatMessage>, contextText: String): String {
        val systemText = if (contextText.isBlank()) {
            SYSTEM_INSTRUCTION
        } else {
            "$SYSTEM_INSTRUCTION\n\nContexto atual do jogador:\n$contextText"
        }

        val contents = JSONArray()
        // Gemini roles: "user" and "model". Keep the tail of the conversation.
        val recent = history.takeLast(20)
        for (message in recent) {
            val role = if (message.role == "assistant") "model" else "user"
            contents.put(
                JSONObject()
                    .put("role", role)
                    .put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", message.text))
                    )
            )
        }
        if (contents.length() == 0) {
            contents.put(
                JSONObject()
                    .put("role", "user")
                    .put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", "Olá! Me ajude com meu dia."))
                    )
            )
        }

        val payload = JSONObject()
            .put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemText))
                )
            )
            .put("contents", contents)
            .put(
                "generationConfig",
                JSONObject()
                    .put("temperature", 0.7)
                    .put("maxOutputTokens", 512)
            )

        val url = "$BASE_URL/v1beta/models/$model:generateContent"

        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        return withContext(Dispatchers.IO) {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Gemini HTTP ${response.code}")
                }
                val body = response.body?.string()
                    ?: throw IOException("Gemini: empty response")
                extractText(body)
            }
        }
    }

    private fun extractText(body: String): String {
        val text = JSONObject(body)
            .getJSONArray("candidates")
            .getJSONObject(0)
            .getJSONObject("content")
            .getJSONArray("parts")
            .getJSONObject(0)
            .getString("text")
        return text.trim().ifBlank { throw IOException("Gemini: empty text") }
    }
}
