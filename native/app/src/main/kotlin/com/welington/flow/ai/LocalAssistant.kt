package com.welington.flow.ai

import com.welington.flow.data.ChatMessage
import com.welington.flow.data.FlowRepository
import com.welington.flow.ui.FLOW_ZONE
import com.welington.flow.ui.formatTime
import com.welington.flow.ui.todayKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/**
 * Rule-based local assistant. No network, no API key: it understands a few
 * Portuguese commands and answers from the local Room database.
 *
 * Commands:
 * - "criar evento <título> <HH:mm> <HH:mm>" — creates an event for today
 * - "missões de hoje" — lists today's daily missions
 * - "meu ouro" — current gold
 * - "minha energia" — HP and mana
 * - "meu nível" — level, XP and streak
 * - "lembrar <texto>" — saves a memory
 * - "ajuda" — lists the commands
 */
class LocalAssistant(private val repo: FlowRepository) : AssistantService {

    private val _isOnline = MutableStateFlow(false)
    override val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val createEventRegex =
        Regex("""^criar evento\s+(.+?)\s+(\d{1,2}:\d{2})\s+(\d{1,2}:\d{2})\s*$""", RegexOption.IGNORE_CASE)
    private val rememberRegex =
        Regex("""^lembrar\s+(.+)$""", RegexOption.IGNORE_CASE)

    override suspend fun reply(history: List<ChatMessage>, contextText: String): String {
        val raw = history.lastOrNull { it.role == "user" }?.text?.trim().orEmpty()
        val text = raw.lowercase()

        createEventRegex.find(raw)?.let { match ->
            return createEvent(match)
        }
        if (text.startsWith("criar evento")) {
            return "Para criar um evento diga: criar evento <título> <início HH:mm> <fim HH:mm>. " +
                "Exemplo: criar evento Inglês 14:00 15:00."
        }
        rememberRegex.find(raw)?.let { match ->
            val memory = match.groupValues[1].trim()
            repo.chat.addMemory(memory)
            return "Anotado: \"$memory\". Vou lembrar disso, Capitão."
        }

        return when {
            "miss" in text -> missionsToday()
            "ouro" in text -> gold()
            "energia" in text || "hp" in text || "mana" in text -> energy()
            "nível" in text || "nivel" in text || "xp" in text || "sequ" in text -> level()
            "ajuda" in text || "comandos" in text || "o que você" in text -> help()
            else -> "Estou offline, mas posso ajudar: diga \"ajuda\" para ver os comandos " +
                "ou \"missões de hoje\" para ver suas missões."
        }
    }

    private suspend fun createEvent(match: MatchResult): String {
        val title = match.groupValues[1].trim()
        val start = parseTime(match.groupValues[2]) ?: return "Horário de início inválido. Use HH:mm, como 14:00."
        val end = parseTime(match.groupValues[3]) ?: return "Horário de fim inválido. Use HH:mm, como 15:00."
        if (end <= start) return "O fim precisa ser depois do início, Capitão."
        repo.events.addEvent(title, start, end, todayKey(), "Acampamento")
        return "Evento \"$title\" criado hoje das ${formatTime(start)} às ${formatTime(end)}. Boa missão, Capitão!"
    }

    /** "HH:mm" today in the Flow timezone, as epoch millis; null if invalid. */
    private fun parseTime(hhmm: String): Long? {
        val parts = hhmm.split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return LocalDate.now(FLOW_ZONE)
            .atTime(hour, minute)
            .atZone(FLOW_ZONE)
            .toInstant()
            .toEpochMilli()
    }

    private suspend fun missionsToday(): String {
        val missions = repo.missions.missionsForDateFlow(todayKey()).first()
        if (missions.isEmpty()) return "Você não tem missões diárias hoje. Descanse, Capitão."
        val done = missions.count { it.done }
        val lines = missions.joinToString("\n") { m ->
            "${if (m.done) "✓" else "•"} ${m.title}"
        }
        return "Missões de hoje ($done/${missions.size} concluídas):\n$lines"
    }

    private suspend fun gold(): String {
        val profile = repo.character.ensureProfile()
        return "Você tem ${profile.gold} de ouro, Capitão."
    }

    private suspend fun energy(): String {
        val profile = repo.character.ensureProfile()
        return "Sua energia: HP ${profile.hp}/${profile.maxHp}, Mana ${profile.mana}/${profile.maxMana}."
    }

    private suspend fun level(): String {
        val profile = repo.character.ensureProfile()
        return "Você está no nível ${profile.level} com ${profile.xp} XP " +
            "e ${profile.streakDays} dias de sequência. Continue assim!"
    }

    private fun help(): String = """
        Comandos que entendo:
        • criar evento <título> <início HH:mm> <fim HH:mm>
        • missões de hoje
        • meu ouro
        • minha energia
        • meu nível
        • lembrar <texto>
    """.trimIndent()
}
