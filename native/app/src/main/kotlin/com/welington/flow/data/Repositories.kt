package com.welington.flow.data

import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID

val FLOW_ZONE_ID: ZoneId = ZoneId.of("America/Campo_Grande")

fun dataTodayKey(): String = LocalDate.now(FLOW_ZONE_ID).toString()

class CharacterRepository(private val dao: CharacterDao) {
    fun profileFlow(): Flow<CharacterProfile?> = dao.profileFlow()

    suspend fun ensureProfile(): CharacterProfile {
        return dao.profileOnce() ?: CharacterProfile().also { dao.upsert(it) }
    }

    /** Applies an XP delta (negative allowed); level follows the total. */
    suspend fun adjustXp(delta: Int) {
        val p = ensureProfile()
        val total = (p.xp + delta).coerceAtLeast(0)
        dao.upsert(p.copy(xp = total, level = total / GameRules.XP_PER_LEVEL + 1))
    }

    suspend fun adjustGold(delta: Int) {
        val p = ensureProfile()
        dao.upsert(p.copy(gold = (p.gold + delta).coerceAtLeast(0)))
    }

    suspend fun setEnergy(hp: Int, mana: Int) {
        val p = ensureProfile()
        dao.upsert(p.copy(hp = hp.coerceIn(0, p.maxHp), mana = mana.coerceIn(0, p.maxMana)))
    }

    suspend fun setStreak(days: Int) {
        val p = ensureProfile()
        dao.upsert(p.copy(streakDays = days.coerceAtLeast(0)))
    }
}

/**
 * The game engine: every XP/gold award goes through the idempotency
 * ledger, so a double tap, a re-play or a restart can never farm
 * anything (decisions 1, 5, 6, 10, 16).
 */
class GameEngine(
    private val db: FlowDatabase,
    val settings: SettingsStore
) {
    private val characterDao = db.characterDao()
    private val goldDao = db.goldDao()
    private val ledgerDao = db.xpLedgerDao()
    private val eventDao = db.eventDao()
    private val missionDao = db.missionDao()
    private val enemyDao = db.enemyDao()
    private val damageRuleDao = db.damageRuleDao()
    private val metaDao = db.metaDao()
    private val character = CharacterRepository(characterDao)

    // ---- ledger ----

    /** Awards XP/gold once per [key]; returns false when already awarded. */
    suspend fun award(
        key: String,
        kind: String,
        dateKey: String,
        areaName: String,
        xp: Int,
        gold: Int,
        reason: String
    ): Boolean {
        val rowId = ledgerDao.insert(
            XpLedger(
                key = key, kind = kind, dateKey = dateKey, areaName = areaName,
                xp = xp, gold = gold, createdAt = System.currentTimeMillis()
            )
        )
        if (rowId == -1L) return false
        if (xp != 0) character.adjustXp(xp)
        if (gold != 0) {
            character.adjustGold(gold)
            goldDao.insert(GoldLedger(amount = gold, reason = reason, createdAt = System.currentTimeMillis()))
        }
        return true
    }

    /** Reverses an award (decision 16: unchecking a task). */
    suspend fun reverse(key: String) {
        val entry = ledgerDao.byKey(key) ?: return
        ledgerDao.deleteByKey(key)
        if (entry.xp != 0) character.adjustXp(-entry.xp)
        if (entry.gold != 0) {
            character.adjustGold(-entry.gold)
            goldDao.insert(
                GoldLedger(amount = -entry.gold, reason = "Estorno", createdAt = System.currentTimeMillis())
            )
        }
    }

    // ---- combo (decision 6, 7) ----

    private suspend fun comboState(today: String): RpgState {
        val state = metaDao.rpgStateOnce() ?: RpgState()
        if (state.comboDateKey != today) {
            val reset = state.copy(combo = 0, comboDateKey = today)
            metaDao.upsertRpgState(reset)
            return reset
        }
        return state
    }

    suspend fun comboActive(today: String): Boolean =
        comboState(today).combo >= GameRules.COMBO_MIN

    suspend fun areasOnce(): List<Area> = db.areaDao().allOnce()

    suspend fun comboCount(today: String): Int = comboState(today).combo

    suspend fun addCombo(today: String) {
        incrementCombo(today)
    }

    private suspend fun incrementCombo(today: String) {
        val state = comboState(today)
        metaDao.upsertRpgState(state.copy(combo = state.combo + 1))
    }

    // ---- work schedule (decision 18) ----

    suspend fun isWorkInstant(instantMillis: Long): Boolean {
        val anchor = settings.workAnchorDate.first()
        val period = settings.workPeriodHours.first()
        val work = settings.workHours.first()
        return isWorkInstant(instantMillis, anchor, period, work, FLOW_ZONE_ID)
    }

    // ---- energy (decision 2) ----

    /** HP/Mana are derived for the day: a new day restores HP by itself. */
    suspend fun recomputeEnergy(dateKey: String) {
        val events = eventDao.eventsForDateOnce(dateKey)
        val tasks = eventDao.tasksForDateOnce(dateKey)
        val areas = db.areaDao().allOnce()
        val eventById = events.associateBy { it.id }

        var finished = 0
        var active = 0
        var recoveryFinished = 0
        for (event in events) {
            val titleFold = foldText(event.title)
            if (titleFold == "acordar" || titleFold == "dormir") continue
            val recovery = isRecoveryTitle(event.title, null)
            when {
                event.status == "concluido" && recovery -> recoveryFinished++
                event.status == "concluido" -> finished++
                event.sessionStatus == "running" || event.sessionStatus == "paused" -> {
                    if (!recovery) active++
                }
            }
        }
        var restoreTasks = 0
        for (task in tasks) {
            if (!task.done) continue
            val event = eventById[task.eventId] ?: continue
            val eventArea = keywordAreaFor(event.title, areas)?.name
            if (isBreakTitle(task.title)) {
                restoreTasks++
            } else {
                val t = foldText(task.title)
                if ("oracao" in t || "rezar" in t) restoreTasks++
                else if (eventArea != null && foldText(eventArea) == "espiritual") restoreTasks++
            }
        }
        val rest = metaDao.restCreditOnce(dateKey) ?: RestCredit(dateKey)
        val hp = (100 - GameRules.HP_PER_FINISH * finished - GameRules.HP_PER_ACTIVE * active +
            rest.hp + GameRules.RECOVERY_HP_PER_FINISH * recoveryFinished).coerceIn(0, 100)
        val mana = (100 - GameRules.MANA_PER_FINISH * finished +
            GameRules.MANA_PER_RESTORE_TASK * restoreTasks + rest.mana +
            GameRules.RECOVERY_MANA_PER_FINISH * recoveryFinished).coerceIn(0, 100)
        character.setEnergy(hp, mana)
    }

    /** Descansar: +25 HP / +25 mana, capped at 100. False when already full. */
    suspend fun rest(dateKey: String): Boolean {
        recomputeEnergy(dateKey)
        val profile = character.ensureProfile()
        val addHp = minOf(GameRules.REST_CHUNK, 100 - profile.hp)
        val addMana = minOf(GameRules.REST_CHUNK, 100 - profile.mana)
        if (addHp <= 0 && addMana <= 0) return false
        val current = metaDao.restCreditOnce(dateKey) ?: RestCredit(dateKey)
        metaDao.upsertRestCredit(current.copy(hp = current.hp + addHp, mana = current.mana + addMana))
        recomputeEnergy(dateKey)
        return true
    }

    // ---- damage & enemies (decisions 7, 8, 11–14) ----

    /** Recomputes every area enemy's damage for [dateKey] from task timers. */
    suspend fun applyDamage(dateKey: String) {
        val events = eventDao.eventsForDateOnce(dateKey)
        val tasks = eventDao.tasksForDateOnce(dateKey)
        val areas = db.areaDao().allOnce()
        val rules = damageRuleDao.allFlow().first().associateBy { it.areaName }
        val eventById = events.associateBy { it.id }
        val combo = comboActive(dateKey)

        // Elapsed damage time per area, by task keyword (decision 13).
        val msByArea = mutableMapOf<String, Long>()
        for (task in tasks) {
            val event = eventById[task.eventId] ?: continue
            if (event.status == "cancelado") continue
            if (isBreakTitle(task.title)) continue
            if (isRecoveryTitle(event.title, null)) continue
            val area = keywordAreaFor(task.title, areas)
                ?: keywordAreaFor(event.title, areas)
                ?: continue
            msByArea[area.name] = (msByArea[area.name] ?: 0L) + task.damageMs
        }

        for (area in areas) {
            val rule = rules[area.name]
            val minutesPerDamage = rule?.minutes ?: GameRules.DEFAULT_DAMAGE_MINUTES
            val damagePerChunk = rule?.damage ?: GameRules.DEFAULT_DAMAGE
            if (minutesPerDamage <= 0) continue
            val minutes = (msByArea[area.name] ?: 0L) / 60_000L
            var damage = ((minutes / minutesPerDamage) * damagePerChunk).toInt()
            if (combo) damage *= 2 // decision 7
            val progress = enemyDao.progressOnce(area.name) ?: EnemyProgress(area.name)
            val existing = enemyDao.dailyOnce(dateKey, area.name)
            val daily = existing ?: EnemyDaily(dateKey, area.name, progress.tier)
            var defeated = daily.defeated
            var xpAwarded = daily.xpAwarded
            var tier = progress.tier
            var wins = progress.winsAtTier
            if (!defeated && damage >= enemyHpFor(tier)) {
                defeated = true
                xpAwarded = enemyXpFor(tier)
                val enemyName = enemyNameFor(area.name, tier)
                award(
                    key = "enemy:$dateKey:${area.name}", kind = "enemy",
                    dateKey = dateKey, areaName = area.name,
                    xp = xpAwarded, gold = 0, reason = "Inimigo vencido: $enemyName"
                )
                wins++
                if (wins >= GameRules.ENEMY_WINS_TO_LEVEL && tier < GameRules.ENEMY_MAX_TIER) {
                    tier++
                    wins = 0
                }
                enemyDao.upsertProgress(progress.copy(tier = tier, winsAtTier = wins))
                // The daily mission of this area completes with the enemy.
                val mission = missionDao.missionsForDateOnce(dateKey)
                    .firstOrNull { it.areaName == area.name && !it.done }
                if (mission != null) {
                    missionDao.update(mission.copy(done = true))
                    award(
                        key = "mission:${mission.id}", kind = "mission",
                        dateKey = dateKey, areaName = area.name,
                        xp = GameRules.XP_DAILY_MISSION, gold = GameRules.GOLD_DAILY_MISSION,
                        reason = "Missão diária: ${mission.title}"
                    )
                }
            }
            enemyDao.upsertDaily(daily.copy(tier = tier, damage = damage, defeated = defeated, xpAwarded = xpAwarded))
        }
    }

    // ---- daily missions (decision 15) ----

    /** Up to 3 missions from the most neglected areas; tiebreak uses only
     *  the XP of the last 14 days (not lifetime XP). Stable within the day. */
    suspend fun ensureDailyMissions(dateKey: String, areas: List<Area>) {
        if (missionDao.missionsForDateOnce(dateKey).isNotEmpty()) return
        val today = LocalDate.parse(dateKey)
        val windowStart = today.minusDays(GameRules.DAILY_MISSION_WINDOW_DAYS).toString()
        val yesterday = today.minusDays(1).toString()
        val candidates = areas.filter { foldText(it.name) != "sono" }
        // DAO calls are suspend: score first, then sort with plain values.
        val scored = candidates.map { area ->
            val last = ledgerDao.lastActivityDateByArea(area.name) ?: "0000-00-00"
            val xp14 = ledgerDao.sumXpByAreaSince(area.name, windowStart, yesterday)
            area to (last to xp14)
        }
        val ranked = scored.sortedWith(
            compareBy({ it.second.first }, { it.second.second })
        ).map { it.first }
        ranked.take(GameRules.DAILY_MISSION_COUNT).forEach { area ->
            missionDao.insert(
                DailyMission(dateKey = dateKey, areaId = area.id, areaName = area.name, title = "Treinar ${area.name}")
            )
        }
    }

    // ---- day settle, streak, boss (decisions 3, 5, 17) ----

    /** Settles one past day: −10 XP per unfinished daily mission (decision 5). */
    suspend fun settleDay(dateKey: String) {
        for (mission in missionDao.missionsForDateOnce(dateKey)) {
            if (!mission.done) {
                award(
                    key = "penalty:${mission.id}", kind = "penalty",
                    dateKey = dateKey, areaName = mission.areaName,
                    xp = -GameRules.XP_DAILY_MISSION_PENALTY, gold = 0,
                    reason = "Missão diária não concluída"
                )
            }
        }
    }

    /** Streak: consecutive days ending today that were completed or had no
     *  missions (decision 17 — a mission-less day never breaks it). */
    suspend fun updateStreak(todayKey: String) {
        var streak = 0
        var day = LocalDate.parse(todayKey)
        // Today still open: it neither counts nor breaks the streak.
        if (!isGoodStreakDay(day.toString())) day = day.minusDays(1)
        var guard = 0
        while (guard++ < 366 && isGoodStreakDay(day.toString())) {
            streak++
            day = day.minusDays(1)
        }
        character.setStreak(streak)
    }

    private suspend fun isGoodStreakDay(dateKey: String): Boolean {
        if (metaDao.isDayCompleted(dateKey)) return true
        val missions = missionDao.missionsForDateOnce(dateKey)
        if (missions.isEmpty()) return true
        return missions.all { it.done }
    }

    /** Day complete: all non-cancelled events done → +30 XP / +30 gold. */
    suspend fun checkDayComplete(dateKey: String) {
        val dayEvents = eventDao.eventsForDateOnce(dateKey)
            .filter { it.status != "cancelado" }
        val complete = dayEvents.isNotEmpty() && dayEvents.all { it.status == "concluido" }
        if (complete) {
            val paid = award(
                key = "day:$dateKey", kind = "day", dateKey = dateKey, areaName = "",
                xp = GameRules.XP_DAY_BONUS, gold = GameRules.GOLD_DAY_BONUS,
                reason = "Dia completo"
            )
            if (paid) metaDao.markDayCompleted(CompletedDay(dateKey))
        } else {
            metaDao.unmarkDayCompleted(dateKey)
        }
        updateStreak(dataTodayKey())
    }

    /** Weekly boss progress: areas with ≥1 completed activity this week. */
    suspend fun bossProgress(dateKey: String): Pair<Int, Int> {
        val areas = db.areaDao().allOnce()
        if (areas.isEmpty()) return 0 to 0
        val monday = LocalDate.parse(weekStartMonday(LocalDate.parse(dateKey)))
        val sunday = monday.plusDays(6)
        val events = eventDao.eventsForRangeFlow(monday.toString(), sunday.toString()).first()
        val tasks = eventDao.tasksForRangeOnce(monday.toString(), sunday.toString())
        val eventById = events.associateBy { it.id }
        val covered = mutableSetOf<String>()
        for (event in events) {
            if (event.status != "concluido") continue
            keywordAreaFor(event.title, areas)?.let { covered.add(it.name) }
        }
        for (task in tasks) {
            if (!task.done) continue
            val event = eventById[task.eventId] ?: continue
            keywordAreaFor(task.title, areas)?.let { covered.add(it.name) }
                ?: keywordAreaFor(event.title, areas)?.let { covered.add(it.name) }
        }
        return covered.size to areas.size
    }

    /** Defeat is automatic when every area has ≥1 activity in the week
     *  (decision 3 — no button). */
    suspend fun checkBoss(dateKey: String) {
        val weekStart = weekStartMonday(LocalDate.parse(dateKey))
        if (metaDao.bossWeekOnce(weekStart) != null) return
        val (covered, total) = bossProgress(dateKey)
        if (total > 0 && covered >= total) {
            val paid = award(
                key = "boss:$weekStart", kind = "boss", dateKey = dateKey, areaName = "",
                xp = GameRules.XP_BOSS, gold = 0, reason = "Chefe da semana"
            )
            if (paid) metaDao.upsertBossWeek(BossWeek(weekStart))
        }
    }

    /** Morning refresh: settle past days, generate missions, damage, energy. */
    suspend fun refreshToday() {
        val today = dataTodayKey()
        val todayDate = LocalDate.parse(today)
        for (i in 1..7) {
            settleDay(todayDate.minusDays(i.toLong()).toString())
        }
        val areas = db.areaDao().allOnce()
        ensureDailyMissions(today, areas)
        applyDamage(today)
        recomputeEnergy(today)
        checkBoss(today)
        updateStreak(today)
    }
}

class EventRepository(
    private val dao: EventDao,
    private val engine: GameEngine
) {
    fun eventsForDateFlow(dateKey: String): Flow<List<DayEvent>> = dao.eventsForDateFlow(dateKey)
    fun eventsForRangeFlow(fromKey: String, toKey: String): Flow<List<DayEvent>> =
        dao.eventsForRangeFlow(fromKey, toKey)

    fun tasksForEventFlow(eventId: String): Flow<List<EventTask>> = dao.tasksForEventFlow(eventId)
    fun tasksForDateFlow(dateKey: String): Flow<List<EventTask>> = dao.tasksForDateFlow(dateKey)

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

    /**
     * Iniciar (or De novo on a finished session): starts the play session.
     * On-time play (±5 min, decision 9) awards +10 XP / +5 gold and counts
     * for the combo — once only, by ledger key, so re-play and restart
     * can never farm it (decision 6).
     */
    suspend fun startPlay(eventId: String) {
        val event = dao.byId(eventId) ?: return
        if (event.status == "cancelado") return
        when (event.sessionStatus) {
            "running" -> return
            "finished" -> {
                // De novo: play again, no XP, no combo.
                dao.upsert(event.copy(sessionStatus = "running"))
                engine.recomputeEnergy(event.dateKey)
            }
            else -> {
                val now = System.currentTimeMillis()
                val onTime = kotlin.math.abs(now - event.startMillis) <=
                    GameRules.PLAY_TOLERANCE_MINUTES * 60_000L
                if (onTime) {
                    val areas = engine.areasOnce()
                    val areaName = keywordAreaFor(event.title, areas)?.name ?: ""
                    val paid = engine.award(
                        key = "play:${event.id}", kind = "play",
                        dateKey = event.dateKey, areaName = areaName,
                        xp = GameRules.XP_PLAY_ON_TIME, gold = GameRules.GOLD_PLAY_ON_TIME,
                        reason = "Play no horário: ${event.title}"
                    )
                    // Combo increments only when the play actually paid.
                    if (paid) engine.addCombo(event.dateKey)
                }
                dao.upsert(event.copy(sessionStatus = "running"))
                engine.recomputeEnergy(event.dateKey)
            }
        }
    }

    suspend fun pausePlay(eventId: String) {
        val event = dao.byId(eventId) ?: return
        if (event.sessionStatus != "running") return
        dao.upsert(event.copy(sessionStatus = "paused"))
        engine.recomputeEnergy(event.dateKey)
    }

    suspend fun resumePlay(eventId: String) {
        val event = dao.byId(eventId) ?: return
        if (event.sessionStatus != "paused") return
        dao.upsert(event.copy(sessionStatus = "running"))
        engine.recomputeEnergy(event.dateKey)
    }

    /**
     * Concluir — the single finishing verb (no separate "Encerrar"):
     * +20 XP / +20 gold, doubled by epic (play/finish only, decision 10)
     * and by an active combo.
     */
    suspend fun finishEvent(eventId: String) {
        val event = dao.byId(eventId) ?: return
        if (event.status == "concluido") return
        val today = dataTodayKey()
        val areas = engine.areasOnce()
        val areaName = keywordAreaFor(event.title, areas)?.name ?: ""
        val tasks = dao.tasksForEventFlow(eventId).first()
        val taskMinutes = tasks.sumOf { it.timerMinutes }
        val epic = isEpicMission(event.title, taskMinutes, engine.isWorkInstant(event.startMillis))
        var multiplier = 1
        if (epic) multiplier *= 2
        if (engine.comboActive(today)) multiplier *= 2
        dao.upsert(event.copy(status = "concluido", sessionStatus = "finished"))
        engine.award(
            key = "finish:${event.id}", kind = "finish",
            dateKey = event.dateKey, areaName = areaName,
            xp = GameRules.XP_FINISH * multiplier, gold = GameRules.GOLD_FINISH,
            reason = "Missão concluída: ${event.title}"
        )
        engine.checkDayComplete(event.dateKey)
        engine.checkBoss(event.dateKey)
        engine.recomputeEnergy(event.dateKey)
    }

    /** Recomeçar: clears the session back to idle. No combo, no XP change. */
    suspend fun resetEvent(eventId: String) {
        val event = dao.byId(eventId) ?: return
        if (event.sessionStatus == "idle") return
        dao.upsert(event.copy(sessionStatus = "idle"))
        engine.recomputeEnergy(event.dateKey)
    }

    /** Cancelar: sends the mission to Reagendar (Calendário tab). */
    suspend fun cancelEvent(eventId: String) {
        val event = dao.byId(eventId) ?: return
        if (event.status == "concluido") return
        dao.upsert(event.copy(status = "cancelado", sessionStatus = "idle"))
        engine.checkDayComplete(event.dateKey)
        engine.recomputeEnergy(event.dateKey)
    }

    suspend fun addTask(eventId: String, title: String, timerMinutes: Int = 25) =
        dao.insertTask(EventTask(eventId = eventId, title = title, timerMinutes = timerMinutes))

    /**
     * Checking / unchecking a task (decision 16): checking pays the +5 XP
     * of a keyword from another area; unchecking takes the +5 back and
     * zeroes the task's counted damage.
     */
    suspend fun toggleTask(taskId: Long) {
        val task = dao.taskById(taskId) ?: return
        val event = dao.byId(task.eventId) ?: return
        val areas = engine.areasOnce()
        val eventArea = keywordAreaFor(event.title, areas)
        val taskArea = keywordAreaFor(task.title, areas)
        if (!task.done) {
            dao.upsertTask(task.copy(done = true, damageMs = task.elapsedMs, damageFrozen = false))
            if (taskArea != null && taskArea.name != eventArea?.name &&
                !isBreakTitle(task.title) && !isRecoveryTitle(event.title, eventArea?.name)
            ) {
                engine.award(
                    key = "task:${task.id}", kind = "task",
                    dateKey = event.dateKey, areaName = taskArea.name,
                    xp = GameRules.XP_TASK_AREA, gold = 0,
                    reason = "Tarefa: ${task.title}"
                )
            }
            engine.checkBoss(event.dateKey)
        } else {
            engine.reverse("task:${task.id}")
            dao.upsertTask(task.copy(done = false, damageMs = 0L, damageFrozen = true))
        }
        engine.applyDamage(event.dateKey)
        engine.recomputeEnergy(event.dateKey)
    }

    suspend fun deleteTask(taskId: Long) {
        val task = dao.taskById(taskId) ?: return
        val event = dao.byId(task.eventId)
        dao.deleteTask(taskId)
        // Deleting a task never removes XP or gold already earned.
        if (event != null) engine.applyDamage(event.dateKey)
    }

    /** Only task time counts — the UI timer writes elapsed time here. */
    suspend fun updateTaskElapsed(taskId: Long, elapsedMs: Long) {
        val task = dao.taskById(taskId) ?: return
        val event = dao.byId(task.eventId) ?: return
        val damageMs = if (task.damageFrozen) task.damageMs else elapsedMs
        dao.upsertTask(task.copy(elapsedMs = elapsedMs, damageMs = damageMs))
        engine.applyDamage(event.dateKey)
    }

    /** Change a task's configured timer (long-press on the timer). */
    suspend fun updateTaskTimer(taskId: Long, timerMinutes: Int) {
        val task = dao.taskById(taskId) ?: return
        if (timerMinutes <= 0) return
        dao.upsertTask(task.copy(timerMinutes = timerMinutes))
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
    private val engine: GameEngine
) {
    fun missionsForDateFlow(dateKey: String): Flow<List<DailyMission>> = dao.missionsForDateFlow(dateKey)

    /** Generates up to 3 daily missions from the most neglected areas. */
    suspend fun ensureDailyMissions(dateKey: String, areas: List<Area>) {
        engine.ensureDailyMissions(dateKey, areas)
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
    private val engine = GameEngine(db, settings)
    val character = CharacterRepository(db.characterDao())
    val gold = GoldRepository(db.goldDao(), db.characterDao())
    val events = EventRepository(db.eventDao(), engine)
    val missions = MissionRepository(db.missionDao(), engine)
    val chat = ChatRepository(db.chatDao())
    private val areaDao = db.areaDao()
    private val eventDao = db.eventDao()
    private val enemyDao = db.enemyDao()
    private val damageRuleDao = db.damageRuleDao()

    fun areasFlow(): Flow<List<Area>> = areaDao.allFlow()
    suspend fun addArea(name: String, keywords: String = "", colorHex: String = "#2E6B4F") =
        areaDao.insert(Area(name = name, keywords = keywords, colorHex = colorHex))

    fun enemyDailyFlow(dateKey: String): Flow<List<EnemyDaily>> = enemyDao.dailyForDateFlow(dateKey)
    fun enemyProgressFlow(): Flow<List<EnemyProgress>> = enemyDao.progressFlow()
    fun damageRulesFlow(): Flow<List<DamageRule>> = damageRuleDao.allFlow()

    suspend fun setDamageRule(areaName: String, minutes: Int, damage: Int) {
        if (minutes <= 0 || damage < 0) return
        damageRuleDao.upsert(DamageRule(areaName, minutes, damage))
        engine.applyDamage(dataTodayKey())
    }

    suspend fun bossProgress(dateKey: String): Pair<Int, Int> = engine.bossProgress(dateKey)

    /** Descansar: +25 HP / +25 mana, capped at 100. */
    suspend fun rest(): Boolean = engine.rest(dataTodayKey())

    /** Morning refresh: settle past days, missions, damage, energy, boss. */
    suspend fun refreshToday() = engine.refreshToday()

    suspend fun isWorkToday(): Boolean {
        val startOfDay = LocalDate.parse(dataTodayKey())
            .atStartOfDay(FLOW_ZONE_ID).toInstant().toEpochMilli()
        return engine.isWorkInstant(startOfDay)
    }
}
