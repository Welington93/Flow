package com.welington.flow.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface CharacterDao {
    @Query("SELECT * FROM character_profile WHERE id = 1")
    fun profileFlow(): Flow<CharacterProfile?>

    @Query("SELECT * FROM character_profile WHERE id = 1")
    suspend fun profileOnce(): CharacterProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: CharacterProfile)
}

@Dao
interface AreaDao {
    @Query("SELECT * FROM areas ORDER BY name")
    fun allFlow(): Flow<List<Area>>

    @Query("SELECT * FROM areas ORDER BY name")
    suspend fun allOnce(): List<Area>

    @Insert
    suspend fun insert(area: Area): Long

    @Update
    suspend fun update(area: Area)

    @Delete
    suspend fun delete(area: Area)
}

@Dao
interface EventDao {
    @Query("SELECT * FROM day_events WHERE dateKey = :dateKey ORDER BY startMillis")
    fun eventsForDateFlow(dateKey: String): Flow<List<DayEvent>>

    @Query("SELECT * FROM day_events WHERE dateKey >= :fromKey AND dateKey <= :toKey ORDER BY startMillis")
    fun eventsForRangeFlow(fromKey: String, toKey: String): Flow<List<DayEvent>>

    @Query("SELECT * FROM day_events WHERE dateKey = :dateKey ORDER BY startMillis")
    suspend fun eventsForDateOnce(dateKey: String): List<DayEvent>

    @Query("SELECT * FROM day_events WHERE id = :id")
    suspend fun byId(id: String): DayEvent?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(event: DayEvent)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(events: List<DayEvent>)

    @Query("DELETE FROM day_events WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM event_tasks WHERE eventId = :eventId ORDER BY id")
    fun tasksForEventFlow(eventId: String): Flow<List<EventTask>>

    @Query("SELECT t.* FROM event_tasks t JOIN day_events e ON t.eventId = e.id WHERE e.dateKey = :dateKey ORDER BY t.id")
    fun tasksForDateFlow(dateKey: String): Flow<List<EventTask>>

    @Query("SELECT t.* FROM event_tasks t JOIN day_events e ON t.eventId = e.id WHERE e.dateKey = :dateKey")
    suspend fun tasksForDateOnce(dateKey: String): List<EventTask>

    @Query("SELECT t.* FROM event_tasks t JOIN day_events e ON t.eventId = e.id WHERE e.dateKey >= :fromKey AND e.dateKey <= :toKey")
    suspend fun tasksForRangeOnce(fromKey: String, toKey: String): List<EventTask>

    @Query("SELECT * FROM event_tasks WHERE id = :id")
    suspend fun taskById(id: Long): EventTask?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: EventTask)

    @Insert
    suspend fun insertTask(task: EventTask): Long

    @Query("DELETE FROM event_tasks WHERE id = :id")
    suspend fun deleteTask(id: Long)

    @Query("DELETE FROM event_tasks WHERE eventId = :eventId")
    suspend fun deleteTasksForEvent(eventId: String)
}

@Dao
interface MissionDao {
    @Query("SELECT * FROM daily_missions WHERE dateKey = :dateKey ORDER BY id")
    fun missionsForDateFlow(dateKey: String): Flow<List<DailyMission>>

    @Query("SELECT * FROM daily_missions WHERE dateKey = :dateKey ORDER BY id")
    suspend fun missionsForDateOnce(dateKey: String): List<DailyMission>

    @Insert
    suspend fun insert(mission: DailyMission): Long

    @Update
    suspend fun update(mission: DailyMission)

    @Query("DELETE FROM daily_missions WHERE dateKey = :dateKey")
    suspend fun deleteForDate(dateKey: String)
}

@Dao
interface GoldDao {
    @Query("SELECT * FROM gold_ledger ORDER BY createdAt DESC LIMIT 100")
    fun ledgerFlow(): Flow<List<GoldLedger>>

    @Insert
    suspend fun insert(entry: GoldLedger): Long
}

@Dao
interface XpLedgerDao {
    @Query("SELECT COUNT(*) FROM xp_ledger WHERE `key` = :key")
    suspend fun countByKey(key: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: XpLedger): Long

    @Query("DELETE FROM xp_ledger WHERE `key` = :key")
    suspend fun deleteByKey(key: String)

    @Query("SELECT * FROM xp_ledger WHERE `key` = :key LIMIT 1")
    suspend fun byKey(key: String): XpLedger?

    /** XP earned in one area in a date window (inclusive), for the daily-mission tiebreak. */
    @Query("SELECT COALESCE(SUM(xp), 0) FROM xp_ledger WHERE areaName = :area AND dateKey >= :fromKey AND dateKey <= :toKey AND xp > 0")
    suspend fun sumXpByAreaSince(area: String, fromKey: String, toKey: String): Int

    /** Latest date with XP in one area, or null when the area never earned XP. */
    @Query("SELECT MAX(dateKey) FROM xp_ledger WHERE areaName = :area AND xp > 0")
    suspend fun lastActivityDateByArea(area: String): String?
}

@Dao
interface EnemyDao {
    @Query("SELECT * FROM enemy_progress ORDER BY areaName")
    fun progressFlow(): Flow<List<EnemyProgress>>

    @Query("SELECT * FROM enemy_progress WHERE areaName = :area")
    suspend fun progressOnce(area: String): EnemyProgress?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: EnemyProgress)

    @Query("SELECT * FROM enemy_daily WHERE dateKey = :dateKey ORDER BY areaName")
    fun dailyForDateFlow(dateKey: String): Flow<List<EnemyDaily>>

    @Query("SELECT * FROM enemy_daily WHERE dateKey = :dateKey AND areaName = :area")
    suspend fun dailyOnce(dateKey: String, area: String): EnemyDaily?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDaily(daily: EnemyDaily)
}

@Dao
interface DamageRuleDao {
    @Query("SELECT * FROM damage_rules ORDER BY areaName")
    fun allFlow(): Flow<List<DamageRule>>

    @Query("SELECT * FROM damage_rules WHERE areaName = :area")
    suspend fun byArea(area: String): DamageRule?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: DamageRule)
}

@Dao
interface MetaDao {
    @Query("SELECT * FROM rpg_state WHERE id = 1")
    suspend fun rpgStateOnce(): RpgState?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRpgState(state: RpgState)

    @Query("SELECT EXISTS(SELECT 1 FROM completed_days WHERE dateKey = :dateKey)")
    suspend fun isDayCompleted(dateKey: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun markDayCompleted(day: CompletedDay)

    @Query("DELETE FROM completed_days WHERE dateKey = :dateKey")
    suspend fun unmarkDayCompleted(dateKey: String)

    @Query("SELECT * FROM boss_weeks WHERE weekStart = :weekStart")
    suspend fun bossWeekOnce(weekStart: String): BossWeek?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBossWeek(week: BossWeek)

    @Query("SELECT * FROM rest_credits WHERE dateKey = :dateKey")
    suspend fun restCreditOnce(dateKey: String): RestCredit?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRestCredit(credit: RestCredit)
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY createdAt ASC")
    fun messagesFlow(): Flow<List<ChatMessage>>

    @Insert
    suspend fun insert(message: ChatMessage): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearMessages()

    @Query("SELECT * FROM memories ORDER BY createdAt DESC")
    fun memoriesFlow(): Flow<List<MemoryItem>>

    @Insert
    suspend fun insertMemory(memory: MemoryItem): Long

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteMemory(id: Long)

    @Insert
    suspend fun insertCheckin(checkin: EnergyCheckin): Long

    @Query("SELECT * FROM energy_checkins ORDER BY createdAt DESC LIMIT 7")
    fun recentCheckinsFlow(): Flow<List<EnergyCheckin>>
}

/**
 * v1 → v2. Preserves every v1 row — nothing is dropped with data in it.
 *
 * v2 adds 8 tables ([XpLedger], [EnemyProgress], [EnemyDaily], [DamageRule],
 * [CompletedDay], [BossWeek], [RestCredit], [RpgState]) and 4 columns:
 * [DayEvent.sessionStatus], [EventTask.damageMs], [EventTask.damageFrozen]
 * and [DailyMission.areaName]. No v1 table or column is removed and no
 * column changes type, so everything migrates.
 *
 * Why the three altered tables are rebuilt (new table + copy + drop +
 * rename) instead of `ALTER TABLE ... ADD COLUMN ... NOT NULL DEFAULT ...`:
 * Room 2.7 validates a migration by comparing each table — including column
 * DEFAULT values — against the schema derived from the entities. The
 * entities declare no `@ColumnInfo(defaultValue)`, so the expected default is
 * null; but SQLite only allows ADD COLUMN ... NOT NULL with a non-null
 * DEFAULT, and that DEFAULT would then be stored on the column and fail
 * validation ("Migration didn't properly handle ..."). Rebuilding with the
 * exact Room-generated DDL (no DEFAULT clauses) and copying the rows avoids
 * that entirely. The CREATE TABLE statements below are exactly the DDL Room
 * generates for the v2 entities (same column names, types, nullability, key
 * order and the unique index on `xp_ledger`.`key`).
 *
 * Value choices for the new columns, following the v2 rules in
 * Repositories.kt:
 * - `day_events.sessionStatus` = 'idle': no play session was running in v1.
 * - `event_tasks.damageMs` = `elapsedMs`: in v2 checking a task sets
 *   damageMs to the elapsed time, and any elapsed timer counts (decision
 *   12); v1 had no uncheck-freeze, so `damageFrozen` = false (0) for all
 *   rows and no worked time loses its damage credit.
 * - `daily_missions.areaName` is backfilled from `areas.name` via `areaId`
 *   ('' when the area is gone), because v2 matches missions to enemies by
 *   areaName; `areaId` itself is kept unchanged.
 * - `character_profile.mana` keeps its stored value: the v1→v2 change of
 *   the Kotlin default (50 → 100) is not a schema change, it only applies
 *   to profiles created after the upgrade.
 * - The 8 new tables start empty, exactly as on a fresh install; the app
 *   already tolerates that (missing damage rules fall back to the defaults
 *   in GameRules, missing enemy progress starts at tier 1).
 */
private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // ---- 8 new tables ----
        db.execSQL("CREATE TABLE IF NOT EXISTS `xp_ledger` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `key` TEXT NOT NULL, `kind` TEXT NOT NULL, `dateKey` TEXT NOT NULL, `areaName` TEXT NOT NULL, `xp` INTEGER NOT NULL, `gold` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_xp_ledger_key` ON `xp_ledger` (`key`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `enemy_progress` (`areaName` TEXT NOT NULL, `tier` INTEGER NOT NULL, `winsAtTier` INTEGER NOT NULL, PRIMARY KEY(`areaName`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `enemy_daily` (`dateKey` TEXT NOT NULL, `areaName` TEXT NOT NULL, `tier` INTEGER NOT NULL, `damage` INTEGER NOT NULL, `defeated` INTEGER NOT NULL, `xpAwarded` INTEGER NOT NULL, PRIMARY KEY(`dateKey`, `areaName`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `damage_rules` (`areaName` TEXT NOT NULL, `minutes` INTEGER NOT NULL, `damage` INTEGER NOT NULL, PRIMARY KEY(`areaName`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `completed_days` (`dateKey` TEXT NOT NULL, PRIMARY KEY(`dateKey`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `boss_weeks` (`weekStart` TEXT NOT NULL, `defeated` INTEGER NOT NULL, PRIMARY KEY(`weekStart`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `rest_credits` (`dateKey` TEXT NOT NULL, `hp` INTEGER NOT NULL, `mana` INTEGER NOT NULL, PRIMARY KEY(`dateKey`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `rpg_state` (`id` INTEGER NOT NULL, `combo` INTEGER NOT NULL, `comboDateKey` TEXT NOT NULL, PRIMARY KEY(`id`))")

        // ---- day_events: + sessionStatus ----
        db.execSQL("CREATE TABLE IF NOT EXISTS `day_events_new` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `startMillis` INTEGER NOT NULL, `endMillis` INTEGER NOT NULL, `dateKey` TEXT NOT NULL, `status` TEXT NOT NULL, `place` TEXT NOT NULL, `sessionStatus` TEXT NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("INSERT INTO `day_events_new` (`id`, `title`, `startMillis`, `endMillis`, `dateKey`, `status`, `place`, `sessionStatus`) SELECT `id`, `title`, `startMillis`, `endMillis`, `dateKey`, `status`, `place`, 'idle' FROM `day_events`")
        db.execSQL("DROP TABLE `day_events`")
        db.execSQL("ALTER TABLE `day_events_new` RENAME TO `day_events`")

        // ---- event_tasks: + damageMs, damageFrozen ----
        db.execSQL("CREATE TABLE IF NOT EXISTS `event_tasks_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `eventId` TEXT NOT NULL, `title` TEXT NOT NULL, `done` INTEGER NOT NULL, `timerMinutes` INTEGER NOT NULL, `elapsedMs` INTEGER NOT NULL, `damageMs` INTEGER NOT NULL, `damageFrozen` INTEGER NOT NULL)")
        db.execSQL("INSERT INTO `event_tasks_new` (`id`, `eventId`, `title`, `done`, `timerMinutes`, `elapsedMs`, `damageMs`, `damageFrozen`) SELECT `id`, `eventId`, `title`, `done`, `timerMinutes`, `elapsedMs`, `elapsedMs`, 0 FROM `event_tasks`")
        db.execSQL("DROP TABLE `event_tasks`")
        db.execSQL("ALTER TABLE `event_tasks_new` RENAME TO `event_tasks`")

        // ---- daily_missions: + areaName (backfilled from areas) ----
        db.execSQL("CREATE TABLE IF NOT EXISTS `daily_missions_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `dateKey` TEXT NOT NULL, `areaId` INTEGER, `areaName` TEXT NOT NULL, `title` TEXT NOT NULL, `done` INTEGER NOT NULL)")
        db.execSQL("INSERT INTO `daily_missions_new` (`id`, `dateKey`, `areaId`, `areaName`, `title`, `done`) SELECT m.`id`, m.`dateKey`, m.`areaId`, COALESCE(a.`name`, ''), m.`title`, m.`done` FROM `daily_missions` m LEFT JOIN `areas` a ON a.`id` = m.`areaId`")
        db.execSQL("DROP TABLE `daily_missions`")
        db.execSQL("ALTER TABLE `daily_missions_new` RENAME TO `daily_missions`")
    }
}

@Database(
    entities = [
        CharacterProfile::class,
        Area::class,
        DayEvent::class,
        EventTask::class,
        DailyMission::class,
        GoldLedger::class,
        XpLedger::class,
        EnemyProgress::class,
        EnemyDaily::class,
        DamageRule::class,
        CompletedDay::class,
        BossWeek::class,
        RestCredit::class,
        RpgState::class,
        ChatMessage::class,
        MemoryItem::class,
        EnergyCheckin::class
    ],
    version = 2,
    exportSchema = false
)
abstract class FlowDatabase : RoomDatabase() {
    abstract fun characterDao(): CharacterDao
    abstract fun areaDao(): AreaDao
    abstract fun eventDao(): EventDao
    abstract fun missionDao(): MissionDao
    abstract fun goldDao(): GoldDao
    abstract fun xpLedgerDao(): XpLedgerDao
    abstract fun enemyDao(): EnemyDao
    abstract fun damageRuleDao(): DamageRuleDao
    abstract fun metaDao(): MetaDao
    abstract fun chatDao(): ChatDao

    companion object {
        fun build(context: Context): FlowDatabase =
            Room.databaseBuilder(context, FlowDatabase::class.java, "flow.db")
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
