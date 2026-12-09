package com.welington.flow.ai

import com.welington.flow.data.FlowRepository
import com.welington.flow.ui.FLOW_ZONE
import com.welington.flow.ui.formatTime
import com.welington.flow.ui.todayKey
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.format.DateTimeFormatter

/**
 * Builds the game-context text sent to the assistant (Gemini) so it can
 * answer about the hero's day without inventing events, missions or numbers.
 * Everything comes from the local Room database.
 */
object AiContext {
    suspend fun buildContextText(repo: FlowRepository): String {
    val today = todayKey()
    val profile = repo.character.ensureProfile()
    val areas = repo.areasFlow().first()
    val events = repo.events.eventsForDateFlow(today).first()
    val missions = repo.missions.missionsForDateFlow(today).first()
    val checkins = repo.chat.recentCheckinsFlow().first().take(7)
    val ledger = repo.gold.ledgerFlow().first().take(10)
    val memories = repo.chat.memoriesFlow().first().take(20)

    val timeFormat = DateTimeFormatter.ofPattern("dd/MM HH:mm")

    return buildString {
        appendLine("Perfil do Capitão: ${profile.playerName}, nível ${profile.level}, " +
            "${profile.xp} XP, sequência de ${profile.streakDays} dias, " +
            "HP ${profile.hp}/${profile.maxHp}, Mana ${profile.mana}/${profile.maxMana}, " +
            "${profile.gold} de ouro.")
        appendLine()

        if (areas.isEmpty()) {
            appendLine("Áreas da vida: nenhuma cadastrada.")
        } else {
            appendLine("Áreas da vida: ${areas.joinToString(", ") { it.name }}.")
        }
        appendLine()

        if (events.isEmpty()) {
            appendLine("Eventos de hoje ($today): nenhum.")
        } else {
            appendLine("Eventos de hoje ($today):")
            for (event in events) {
                appendLine("- ${event.title} (${formatTime(event.startMillis)}–${formatTime(event.endMillis)}), " +
                    "status: ${event.status}, lugar: ${event.place}")
            }
        }
        appendLine()

        if (missions.isEmpty()) {
            appendLine("Missões diárias de hoje: nenhuma.")
        } else {
            appendLine("Missões diárias de hoje:")
            for (mission in missions) {
                appendLine("- ${mission.title} (${if (mission.done) "concluída" else "pendente"})")
            }
        }
        appendLine()

        if (checkins.isEmpty()) {
            appendLine("Check-ins de energia recentes: nenhum.")
        } else {
            appendLine("Últimos check-ins de energia (nível 1–5):")
            for (checkin in checkins) {
                val whenText = timeFormat.format(
                    Instant.ofEpochMilli(checkin.createdAt).atZone(FLOW_ZONE)
                )
                val note = checkin.note.ifBlank { "" }
                appendLine("- $whenText: nível ${checkin.level}${if (note.isNotEmpty()) " — $note" else ""}")
            }
        }
        appendLine()

        if (ledger.isEmpty()) {
            appendLine("Últimos lançamentos de ouro: nenhum.")
        } else {
            appendLine("Últimos lançamentos de ouro:")
            for (entry in ledger) {
                val whenText = timeFormat.format(
                    Instant.ofEpochMilli(entry.createdAt).atZone(FLOW_ZONE)
                )
                val sign = if (entry.amount >= 0) "+" else ""
                appendLine("- $whenText: $sign${entry.amount} ouro — ${entry.reason}")
            }
        }
        appendLine()

        if (memories.isEmpty()) {
            appendLine("Memórias salvas: nenhuma.")
        } else {
            appendLine("Memórias salvas:")
            for (memory in memories) {
                appendLine("- ${memory.text}")
            }
        }
    }.trimEnd()
    }
}
