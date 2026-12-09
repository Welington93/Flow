package com.welington.flow.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID

/** XP awarded per 100 XP. */
const val XP_PER_LEVEL = 100

class CharacterRepository(private val dao: CharacterDao) {
    fun profileFlow(): Flow<CharacterProfile?> = dao.profileFlow()

    suspend fun ensureProfile(): CharacterProfile {
        return dao.profileOnce() ?: CharacterProfile().also { dao.upsert(it) }
    }

    /** Adds XP; returns true when the hero leveled up. */
    suspend fun addXp(amount: Int): Boolean {
        val p = ensureProfile()
        val total = p.xp + amount
        val newLevel = total / XP_PER_LEVEL + 1
        val leveledUp = newLevel > p.level
        dao.upsert(p.copy(xp = total, level = newLevel))
        return leveledUp
    }

    suspend fun addGoldToProfile(amount: Int) {
        val p = ensureProfile()
        dao.upsert(p.copy(gold = p.gold + amount))
    }

    suspend fun setEnergy(hp: Int, mana: Int) {
        val p = ensureProfile()
        dao.upsert(p.copy(hp = hp.coerceIn(0, p.maxHp), mana = mana.coerceIn(0, p.maxMana)))
    }

    suspend fun incrementStreak() {
        val p = ensureProfile()
        dao.upsert(p.copy(streakDays = p.streakDays + 1))
    }
}

class EventRepository(
    private val dao: EventDao,
    private val character: CharacterRepository,
    private val gold: GoldRepository,
    private val onEventCompleted: suspend (dateKey: String) -> Unit
) {
    fun eventsForDateFlow(dateKey: String): Flow<List<DayEvent>> = dao.eventsForDateFlow(dateKey)
    fun eventsForRangeFlow(fromKey: String, toKey: String): Flow<List<DayEvent>> =
        dao.eventsForRangeFlow(fromKey, toKey)

    fun tasksForEventFlow(eventId: String): Flow<List<EventTask>> = dao.tasksForEventFlow(eventId)

    suspend fun addEvent(title: String, startMillis: Long, endMillis: Long, dateKey: String, place: String): String {
        val id = UUID.randomUUID().toString()
        dao.upsert(DayEvent(id, title, startMillis, endMillis, dateKey, "vivo", place))
        return id
    }

    suspend fun updateEvent(event: DayEvent) = dao.upsert(event)

    /** Deleting an event never removes XP or gold already earned. */
    suspend fun deleteEvent(eventId: String) {
        dao.deleteTasksForEvent(eventId)
        dao.deleteById(eventId)
    }

    /** Play on time: +10 XP, +5 gold. */
    suspend fun playOnTime(eventId: String) {
        character.addXp(10)
        gold.earn(5, "Play no horário")
    }

    /** Complete an event: +20 XP, +20 gold; then checks the whole day. */
    suspend fun completeEvent(eventId: String) {
        val event = dao.byId(eventId) ?: return
        if (event.status == "concluido") return
        dao.upsert(event.copy(status = "concluido"))
        character.addXp(20)
        gold.earn(20, "Missão concluída: ${event.title}")
        onEventCompleted(event.dateKey)
    }

    suspend fun closeEvent(eventId: String) {
        val event = dao.byId(eventId) ?: return
        dao.upsert(event.copy(status = "encerrado"))
    }

    suspend fun cancelEvent(eventId: String) {
        val event = dao.byId(eventId) ?: return
        dao.upsert(event.copy(status = "cancelado"))
    }

    suspend fun addTask(eventId: String, title: String, timerMinutes: Int = 25) =
        dao.insertTask(EventTask(eventId = eventId, title = title, timerMinutes = timerMinutes))

    suspend fun toggleTask(taskId: Long) {
        val task = dao.taskById(taskId) ?: return
        dao.upsertTask(task.copy(done = !task.done))
    }

    suspend fun deleteTask(taskId: Long) = dao.deleteTask(taskId)

    /** Only task time counts — the UI timer writes elapsed time here. */
    suspend fun updateTaskElapsed(taskId: Long, elapsedMs: Long) {
        val task = dao.taskById(taskId) ?: return
        dao.upsertTask(task.copy(elapsedMs = elapsedMs))
    }

    /** Replaces the day's events with the ones synced from Google Calendar. */
    suspend fun replaceDayFromCalendar(dateKey: String, events: List<DayEvent>) {
        val current = dao.eventsForDateFlow(dateKey).first()
        for (old in current) {
            dao.deleteTasksForEvent(old.id)
            dao.deleteById(old.id)
        }
        dao.upsertAll(events)
    }
}

class MissionRepository(
    private val dao: MissionDao,
    private val character: CharacterRepository,
    private val gold: GoldRepository
) {
    fun missionsForDateFlow(dateKey: String): Flow<List<DailyMission>> = dao.missionsForDateFlow(dateKey)

    /** Generates up to 3 daily missions from the areas the hero is drifting from. */
    suspend fun ensureDailyMissions(dateKey: String, areas: List<Area>) {
        val existing = dao.missionsForDateFlow(dateKey).first()
        if (existing.isNotEmpty()) return
        areas.take(3).forEach { area ->
            dao.insert(DailyMission(dateKey = dateKey, areaId = area.id, title = "Treinar ${area.name}"))
        }
    }

    /** Complete a daily mission: +15 XP, +15 gold. */
    suspend fun toggleMission(mission: DailyMission) {
        val done = !mission.done
        dao.update(mission.copy(done = done))
        if (done) {
            character.addXp(15)
            gold.earn(15, "Missão diária: ${mission.title}")
        }
    }
}

/** Game gold only — no real-money management (see Models.kt). */
class GoldRepository(
    private val dao: GoldDao,
    private val characterDao: CharacterDao
) {
    fun ledgerFlow(): Flow<List<GoldLedger>> = dao.ledgerFlow()

    suspend fun earn(amount: Int, reason: String) {
        val profile = characterDao.profileOnce() ?: CharacterProfile()
        characterDao.upsert(profile.copy(gold = profile.gold + amount))
        dao.insert(GoldLedger(amount = amount, reason = reason, createdAt = System.currentTimeMillis()))
    }

    /** Returns false when there is not enough gold. */
    suspend fun spend(amount: Int, reason: String): Boolean {
        val profile = characterDao.profileOnce() ?: return false
        if (profile.gold < amount) return false
        characterDao.upsert(profile.copy(gold = profile.gold - amount))
        dao.insert(GoldLedger(amount = -amount, reason = reason, createdAt = System.currentTimeMillis()))
        return true
    }
}

class ChatRepository(private val dao: ChatDao) {
    fun messagesFlow(): Flow<List<ChatMessage>> = dao.messagesFlow()
    fun memoriesFlow(): Flow<List<MemoryItem>> = dao.memoriesFlow()
    fun recentCheckinsFlow(): Flow<List<EnergyCheckin>> = dao.recentCheckinsFlow()

    suspend fun addMessage(role: String, text: String) =
        dao.insert(ChatMessage(role = role, text = text, createdAt = System.currentTimeMillis()))

    suspend fun clearMessages() = dao.clearMessages()

    suspend fun addMemory(text: String) =
        dao.insertMemory(MemoryItem(text = text, createdAt = System.currentTimeMillis()))

    suspend fun forgetMemory(id: Long) = dao.deleteMemory(id)

    suspend fun addCheckin(level: Int, note: String = "") =
        dao.insertCheckin(EnergyCheckin(level = level, note = note, createdAt = System.currentTimeMillis()))
}

/** Facade used by the UI screens. */
class FlowRepository(db: FlowDatabase, val settings: SettingsStore) {
    val character = CharacterRepository(db.characterDao())
    val gold = GoldRepository(db.goldDao(), db.characterDao())
    val events = EventRepository(db.eventDao(), character, gold, ::onEventCompleted)
    val missions = MissionRepository(db.missionDao(), character, gold)
    val chat = ChatRepository(db.chatDao())
    private val areaDao = db.areaDao()
    private val eventDao = db.eventDao()

    fun areasFlow(): Flow<List<Area>> = areaDao.allFlow()
    suspend fun addArea(name: String, keywords: String = "", colorHex: String = "#2E6B4F") =
        areaDao.insert(Area(name = name, keywords = keywords, colorHex = colorHex))

    suspend fun deleteArea(area: Area) = areaDao.delete(area)

    /** All events of the day done: +30 XP, +30 gold, +1 streak day. */
    private suspend fun onEventCompleted(dateKey: String) {
        val dayEvents = eventDao.eventsForDateFlow(dateKey).first()
            .filter { it.status != "cancelado" }
        if (dayEvents.isNotEmpty() && dayEvents.all { it.status == "concluido" }) {
            character.addXp(30)
            gold.earn(30, "Dia completo")
            character.incrementStreak()
        }
    }
}
