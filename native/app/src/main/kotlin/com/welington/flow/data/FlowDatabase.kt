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

@Database(
    entities = [
        CharacterProfile::class,
        Area::class,
        DayEvent::class,
        EventTask::class,
        DailyMission::class,
        GoldLedger::class,
        ChatMessage::class,
        MemoryItem::class,
        EnergyCheckin::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FlowDatabase : RoomDatabase() {
    abstract fun characterDao(): CharacterDao
    abstract fun areaDao(): AreaDao
    abstract fun eventDao(): EventDao
    abstract fun missionDao(): MissionDao
    abstract fun goldDao(): GoldDao
    abstract fun chatDao(): ChatDao

    companion object {
        fun build(context: Context): FlowDatabase =
            Room.databaseBuilder(context, FlowDatabase::class.java, "flow.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
