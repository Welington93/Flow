package com.welington.flow.data

import com.welington.flow.R
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** XP / gold / combat constants — the same values as the web Flow. */
object GameRules {
    const val XP_PER_LEVEL = 100
    const val XP_PLAY_ON_TIME = 10
    const val GOLD_PLAY_ON_TIME = 5
    const val XP_FINISH = 20
    const val GOLD_FINISH = 20
    const val XP_DAY_BONUS = 30
    const val GOLD_DAY_BONUS = 30
    const val XP_DAILY_MISSION = 15
    const val GOLD_DAILY_MISSION = 15
    const val XP_BOSS = 100
    const val XP_TASK_AREA = 5
    const val XP_DAILY_MISSION_PENALTY = 10
    const val COMBO_MIN = 3
    const val ENEMY_MAX_TIER = 5
    const val ENEMY_WINS_TO_LEVEL = 2
    const val DEFAULT_DAMAGE_MINUTES = 5
    const val DEFAULT_DAMAGE = 1
    const val DAILY_MISSION_COUNT = 3
    const val DAILY_MISSION_WINDOW_DAYS = 14L
    /** Play counts as on time from 5 min before to 5 min after the start (decision 9). */
    const val PLAY_TOLERANCE_MINUTES = 5L

    // HP / Mana (decision 2: sleep gives no bonus; the new day restores HP).
    const val HP_PER_FINISH = 10
    const val HP_PER_ACTIVE = 5
    const val MANA_PER_FINISH = 5
    const val MANA_PER_RESTORE_TASK = 15
    const val REST_CHUNK = 25
    const val RECOVERY_HP_PER_FINISH = 20
    const val RECOVERY_MANA_PER_FINISH = 10

    // Work schedule defaults (decision 18).
    const val DEFAULT_WORK_ANCHOR_DATE = "2026-12-06"
    const val DEFAULT_WORK_PERIOD_HOURS = 48
    const val DEFAULT_WORK_HOURS = 12
}

/** Lowercase + strip accents, so "Oração" matches "oracao". */
fun foldText(text: String): String {
    val decomposed = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
    return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
}

/** A "Pausa" task: restores mana, never counts for damage, minutes or +5 XP. */
fun isBreakTitle(title: String): Boolean = "pausa" in foldText(title)

/** The activity bucket of an event, from its title and area words — the
 *  same keyword order as the web Flow (`sceneBucketFor`). */
fun sceneBucketFor(title: String, area: String?): String {
    val t = foldText("$title ${area ?: ""}")
    if (Regex("oracao|rezar|biblia|espiritual|medita").containsMatchIn(t)) return "oracao"
    if (Regex("dormir|sono|deitar").containsMatchIn(t)) return "preparar-dormir"
    if (Regex("hidro|natacao|nadar|piscina|mergulh").containsMatchIn(t)) return "hidro"
    if (Regex("cozinha").containsMatchIn(t) &&
        Regex("organiz|arrum|limp|faxina|guardar").containsMatchIn(t)
    ) return "organizar-cozinha"
    if (Regex("limp|organiz|arrum|faxina|casa|quintal|cozinha.*limp").containsMatchIn(t)) return "limpeza"
    if (Regex("prepar|pronto|adiant").containsMatchIn(t) &&
        !Regex("comida|receita|cozinh|almoco|jantar|refeicao|lanche").containsMatchIn(t)
    ) return "preparacao"
    if (Regex("cozinh|cozinhar|comida|receita|(prepar|prep\\b).*(comida|almoco|jantar|refeicao|lanche)|fazer.*(almoco|jantar|comida)").containsMatchIn(t)) return "cozinha"
    if (Regex("flex|treino|exerc|capoeira|corrida|academia|movimento|alongamento|ginastica|pilates|yoga|musculacao|caminhada|danca|funcional|jiu|boxe|muay|karate|judo|luta").containsMatchIn(t)) return "treino"
    if (Regex("ingles|estud|leitura|ler\\b|aula|curso|programacao|codigo|aprend").containsMatchIn(t)) return "estudo"
    if (Regex("trabalho|reuniao|projeto|computador|escritorio").containsMatchIn(t)) return "trabalho"
    if (Regex("levar|buscar|escola|dirigir|mercado|comprar|banco|consulta|medico|dentista").containsMatchIn(t)) return "deslocamento"
    if (Regex("descans|pausa|relax|banho").containsMatchIn(t)) return "descanso"
    if (Regex("comer|almocar|almoco|jantar|janta|cafe da manha|lanche|refeicao").containsMatchIn(t)) return "refeicao"
    return "geral"
}

/** The scene drawing for a bucket — the real Genshin-style art in
 *  `res/drawable-nodpi/`. Only the exact names the art pass delivered. */
fun sceneDrawableFor(bucket: String): Int = when (bucket) {
    "estudo" -> R.drawable.scene_estudo
    "treino" -> R.drawable.scene_treino
    "oracao" -> R.drawable.scene_oracao
    "trabalho" -> R.drawable.scene_trabalho
    "cozinha" -> R.drawable.scene_cozinha
    "limpeza" -> R.drawable.scene_limpeza
    "organizar-cozinha" -> R.drawable.scene_organizacao
    "preparacao" -> R.drawable.scene_preparacao
    "hidro" -> R.drawable.scene_hidro
    "deslocamento" -> R.drawable.scene_deslocamento
    "descanso" -> R.drawable.scene_descanso
    "refeicao" -> R.drawable.scene_refeicao
    "preparar-dormir" -> R.drawable.scene_dormir
    else -> R.drawable.scene_geral
}

/** A recovery moment, not a battle: eating a meal or sleeping restores
 *  energy instead of draining it. Preparing a meal stays a battle. */
fun isRecoveryBucket(bucket: String): Boolean =
    bucket == "refeicao" || bucket == "preparar-dormir"

fun isRecoveryTitle(title: String, area: String?): Boolean =
    isRecoveryBucket(sceneBucketFor(title, area))

/** The area a title belongs to, by keyword first, then by area name. */
fun keywordAreaFor(title: String, areas: List<Area>): Area? {
    val t = foldText(title)
    for (area in areas) {
        val keywords = area.keywords.split(",")
            .map { foldText(it.trim()) }
            .filter { it.isNotEmpty() }
        if (keywords.any { it in t }) return area
        if (foldText(area.name) in t) return area
    }
    return null
}

/** The bestiary: 14 RPG monsters × 5 tier forms, same as the web Flow. */
private val BESTIARY: List<List<String>> = listOf(
    listOf("Slime", "Slime Verdejante", "Slime Ácido", "Slime Gigante", "Rei Slime"),
    listOf("Goblin", "Goblin Ladrão", "Goblin Guerreiro", "Goblin Xamã", "Rei Goblin"),
    listOf("Esqueleto", "Esqueleto Guerreiro", "Esqueleto Arqueiro", "Esqueleto Cavaleiro", "Lorde Esqueleto"),
    listOf("Lobo Selvagem", "Lobo Cinzento", "Lobo da Lua", "Lobo Alfa", "Rei da Alcáteia"),
    listOf("Aranha Gigante", "Aranha Venenosa", "Aranha Tecelã", "Aranha Rainha Menor", "Rainha Aracnídea"),
    listOf("Orc", "Orc Saqueador", "Orc Brutamontes", "Orc Chefe de Guerra", "Senhor da Guerra Orc"),
    listOf("Morcego das Cavernas", "Morcego Sombrio", "Morcego Vampiro", "Morcego Sangrento", "Príncipe dos Morcegos"),
    listOf("Zumbi", "Zumbi Putrefato", "Zumbi Faminto", "Zumbi Brutal", "Lorde Zumbi"),
    listOf("Golem de Pedra", "Golem de Rocha", "Golem de Ferro", "Golem Guardião", "Golem Ancestral"),
    listOf("Harpia", "Harpia Gritante", "Harpia das Tempestades", "Harpia Matriarca", "Rainha Harpia"),
    listOf("Troll", "Troll das Pontes", "Troll da Montanha", "Troll Brutal", "Rei Troll"),
    listOf("Fantasma", "Fantasma Errante", "Espectro", "Espectro Vingativo", "Lorde Espectral"),
    listOf("Serpente Venenosa", "Serpente das Dunas", "Serpente Gigante", "Serpente Ancestral", "Rainha Serpente"),
    listOf("Minotauro", "Minotauro Guerreiro", "Minotauro Furioso", "Minotauro do Labirinto", "Rei Minotauro")
)

/** Stable hash of a key, so the same area always faces the same monster. */
private fun monsterTiersFor(key: String): List<String> {
    val t = foldText(key)
    var h = 0
    for (c in t) h = (h * 31 + c.code)
    val idx = Math.floorMod(h, BESTIARY.size)
    return BESTIARY[idx]
}

/** The enemy of an area: the bestiary monster of the area, at its tier
 *  (decision 14 — the card shows the area's monster). */
fun enemyNameFor(areaName: String, tier: Int): String {
    val tiers = monsterTiersFor("area:$areaName")
    val idx = tier.coerceIn(1, GameRules.ENEMY_MAX_TIER) - 1
    return tiers.getOrElse(idx) { tiers.first() }
}

fun enemyHpFor(tier: Int): Int = tier.coerceIn(1, GameRules.ENEMY_MAX_TIER) * 10
fun enemyXpFor(tier: Int): Int = tier.coerceIn(1, GameRules.ENEMY_MAX_TIER) * 15

/** Title ladder (decision 4). */
fun rankForLevel(level: Int): String = when {
    level >= 10 -> "Lenda"
    level >= 7 -> "Herói"
    level >= 4 -> "Cavaleiro"
    level >= 2 -> "Aventureiro"
    else -> "Aprendiz"
}

/** Visual loot unlocked by the streak (same milestones as the web Flow). */
fun lootForStreak(streakDays: Int): List<String> = buildList {
    if (streakDays >= 7) add("Barco dourado")
    if (streakDays >= 14) add("Roupa dourada")
    if (streakDays >= 30) add("Ilhas douradas")
}

/** Monday ("yyyy-MM-dd") of the week containing [date]. */
fun weekStartMonday(date: LocalDate): String {
    val monday = date.minusDays((date.dayOfWeek.value - 1).toLong())
    return monday.toString()
}

/**
 * Work schedule (decision 18): repeating cycle of [periodHours] with
 * [workHours] of work from [anchorDate]. True when [instantMillis] falls
 * inside a work window.
 */
fun isWorkInstant(
    instantMillis: Long,
    anchorDate: String,
    periodHours: Int,
    workHours: Int,
    zone: ZoneId
): Boolean {
    val anchor = try {
        LocalDate.parse(anchorDate).atStartOfDay(zone).toInstant().toEpochMilli()
    } catch (_: Exception) {
        return false
    }
    if (periodHours <= 0 || workHours <= 0) return false
    val periodMs = periodHours * 3_600_000L
    val workMs = workHours * 3_600_000L
    val since = instantMillis - anchor
    if (since < 0) return false
    return (since % periodMs) < workMs
}

/** An epic mission: a work day, or ≥120 min of task timers, or a hard title
 *  (decision 10 — the ×2 applies only to play and finish). */
fun isEpicMission(title: String, taskMinutes: Int, workDay: Boolean): Boolean {
    if (workDay) return true
    if (taskMinutes >= 120) return true
    val t = foldText(title)
    return Regex("dificil|epica?|chefe|prova|desafio|trabalho").containsMatchIn(t)
}

/** Days between two "yyyy-MM-dd" keys. */
fun daysBetween(fromKey: String, toKey: String): Long = try {
    ChronoUnit.DAYS.between(LocalDate.parse(fromKey), LocalDate.parse(toKey))
} catch (_: Exception) {
    0L
}

fun instantToDateKey(millis: Long, zone: ZoneId): String =
    Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().toString()
