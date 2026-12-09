package com.welington.flow.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Local data model. Everything lives on the device (Room); nothing is
 * synced to a server. The Google Calendar is only a source of events.
 *
 * Game rules (same as the web Flow):
 * - play no horário: +10 XP, +5 ouro
 * - concluir evento: +20 XP, +20 ouro
 * - todos os eventos do dia concluídos: +30 XP, +30 ouro, +1 dia de sequência
 * - missão diária concluída: +15 XP, +15 ouro
 * - nível a cada 100 XP
 * - só o tempo das tarefas conta; tempo de evento não dá XP nem dano.
 */
@Entity(tableName = "character_profile")
data class CharacterProfile(
    @PrimaryKey val id: Int = 1,
    val level: Int = 1,
    val xp: Int = 0,
    val streakDays: Int = 0,
    val hp: Int = 100,
    val maxHp: Int = 100,
    val mana: Int = 50,
    val maxMana: Int = 100,
    val gold: Int = 0,
    val playerName: String = "Capitão"
)

@Entity(tableName = "areas")
data class Area(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Comma-separated keywords that recognise the area by event/task name. */
    val keywords: String = "",
    val colorHex: String = "#2E6B4F"
)

@Entity(tableName = "day_events")
data class DayEvent(
    @PrimaryKey val id: String,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    /** "yyyy-MM-dd" in America/Campo_Grande. */
    val dateKey: String,
    /** vivo | concluido | encerrado | cancelado */
    val status: String = "vivo",
    val place: String = "Acampamento"
)

@Entity(tableName = "event_tasks")
data class EventTask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventId: String,
    val title: String,
    val done: Boolean = false,
    val timerMinutes: Int = 25,
    val elapsedMs: Long = 0L
)

@Entity(tableName = "daily_missions")
data class DailyMission(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val areaId: Long? = null,
    val title: String,
    val done: Boolean = false
)

/**
 * Game gold ledger. Gold is ONLY the RPG gold earned from missions and
 * progress — there is no real-money management in the native app:
 * no entry categories, no budget, no fixed bills, no debts, no savings goals.
 */
@Entity(tableName = "gold_ledger")
data class GoldLedger(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Int,
    val reason: String,
    val createdAt: Long
)

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** user | assistant */
    val role: String,
    val text: String,
    val createdAt: Long
)

@Entity(tableName = "memories")
data class MemoryItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val createdAt: Long
)

@Entity(tableName = "energy_checkins")
data class EnergyCheckin(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** 1..5 */
    val level: Int,
    val note: String = "",
    val createdAt: Long
)
