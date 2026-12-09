package com.welington.flow.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Local data model. Everything lives on the device (Room); nothing is
 * synced to a server. The Google Calendar is only a source of events.
 *
 * Game rules — the 20 decisions of 2026-12-09
 * (`~/workspace/your_files/revisao-regras-flow.md`):
 * 1. Ouro é ouro de jogo, com ledger (play +5, concluir +20, dia +30,
 *    missão diária +15, em moedas, nunca R$). Sem XP de dinheiro,
 *    sem Gastador, sem lançar gastos.
 * 2. Sono sem bônus: só o dia novo restaura o HP.
 * 3. Chefe da semana: derrota automática quando todas as áreas têm
 *    ≥1 atividade na semana (+100 XP, sem botão).
 * 4. Títulos: Aprendiz (Nv 1), Aventureiro (2), Cavaleiro (4),
 *    Herói (7), Lenda (10).
 * 5. Penalidade −10 XP só para missão diária não finalizada.
 * 6. Combo zera na virada do dia; play sobre sessão finalizada ou
 *    recomeçar não conta para o combo.
 * 7. Combo dobra o dano por tarefas também.
 * 8. Sem golpes manuais: dano só do timer das tarefas.
 * 9. Play até 5 min antes vale +10 e conta para o combo.
 * 10. Épica dobra só play e finish.
 * 11. Tela de Dano para todas as áreas.
 * 12. Qualquer timer decorrido conta dano.
 * 13. Dano pela palavra-chave da tarefa.
 * 14. Inimigo do card = monstro da área.
 * 15. Desempate de missões diárias só com XP dos últimos 14 dias.
 * 16. Desmarcar tarefa remove o +5, o dano e o XP da tarefa.
 * 17. Sequência só quebra quando há missões no dia e nem todas
 *    são concluídas.
 * 18. Escala de trabalho configurável em Ajustes (12×36 padrão,
 *    âncora 2026-12-06, período 48h).
 * 19. Nada do grupo (a) da auditoria: sem jornada, Campanha,
 *    financeiro, Casa, Metas, Atributos, clima, mapa.
 * 20. Sem textos explicativos (T1–T14).
 * Sem mapa (nem 2D nem 3D).
 */
@Entity(tableName = "character_profile")
data class CharacterProfile(
    @PrimaryKey val id: Int = 1,
    val level: Int = 1,
    val xp: Int = 0,
    val streakDays: Int = 0,
    val hp: Int = 100,
    val maxHp: Int = 100,
    val mana: Int = 100,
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
    val place: String = "Acampamento",
    /** idle | running | paused | finished — the event's play session. */
    val sessionStatus: String = "idle"
)

@Entity(tableName = "event_tasks")
data class EventTask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventId: String,
    val title: String,
    val done: Boolean = false,
    val timerMinutes: Int = 25,
    val elapsedMs: Long = 0L,
    /**
     * Elapsed time that counts toward damage. Mirrors [elapsedMs] while
     * the task runs, but is zeroed when the task is unchecked (decision
     * 16) and frozen until it is checked again; a task whose timer ran
     * but was never checked still counts (decision 12).
     */
    val damageMs: Long = 0L,
    val damageFrozen: Boolean = false
)

@Entity(tableName = "daily_missions")
data class DailyMission(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val areaId: Long? = null,
    val areaName: String = "",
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

/**
 * Idempotency ledger for XP and gold (decisions 1, 5, 6, 10, 16).
 * One row per award, keyed by a stable key such as `play:<eventId>`,
 * `finish:<eventId>`, `day:<dateKey>`, `mission:<missionId>`,
 * `task:<taskId>`, `enemy:<dateKey>:<area>`, `boss:<weekStart>` or
 * `penalty:<missionId>`. Re-awarding the same key is a no-op, so a
 * double tap, a re-play or a restart can never farm XP, gold or combo.
 */
@Entity(
    tableName = "xp_ledger",
    indices = [Index(value = ["key"], unique = true)]
)
data class XpLedger(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val key: String,
    /** play | finish | day | mission | task | enemy | boss | penalty */
    val kind: String,
    val dateKey: String,
    val areaName: String = "",
    val xp: Int,
    val gold: Int,
    val createdAt: Long
)

/** Permanent per-area enemy progress: tier 1–5, wins at the current tier. */
@Entity(tableName = "enemy_progress")
data class EnemyProgress(
    @PrimaryKey val areaName: String,
    val tier: Int = 1,
    val winsAtTier: Int = 0
)

/** The area enemy's battle of one day: damage taken, defeated or not. */
@Entity(
    tableName = "enemy_daily",
    primaryKeys = ["dateKey", "areaName"]
)
data class EnemyDaily(
    val dateKey: String,
    val areaName: String,
    val tier: Int,
    val damage: Int = 0,
    val defeated: Boolean = false,
    val xpAwarded: Int = 0
)

/** Editable damage rule, one per area (decision 11: all areas). */
@Entity(tableName = "damage_rules")
data class DamageRule(
    @PrimaryKey val areaName: String,
    val minutes: Int = 5,
    val damage: Int = 1
)

/** Days whose events were all completed (day bonus paid). */
@Entity(tableName = "completed_days")
data class CompletedDay(
    @PrimaryKey val dateKey: String
)

/** Weeks whose weekly boss was defeated (+100 XP, decision 3). */
@Entity(tableName = "boss_weeks")
data class BossWeek(
    @PrimaryKey val weekStart: String,
    val defeated: Boolean = true
)

/** Rest credits of one day (Descansar, +25 HP / +25 mana, decision 2). */
@Entity(tableName = "rest_credits")
data class RestCredit(
    @PrimaryKey val dateKey: String,
    val hp: Int = 0,
    val mana: Int = 0
)

/** Combo counter + the day it belongs to (decision 6: resets at day rollover). */
@Entity(tableName = "rpg_state")
data class RpgState(
    @PrimaryKey val id: Int = 1,
    val combo: Int = 0,
    val comboDateKey: String = ""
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
