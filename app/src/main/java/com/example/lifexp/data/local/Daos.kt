package com.example.lifexp.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Insert
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Delete
    suspend fun delete(task: TaskEntity)

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks ORDER BY dueEpochDay ASC, dueTimeMinutes ASC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE dueEpochDay = :epochDay ORDER BY dueTimeMinutes ASC")
    fun observeForDay(epochDay: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE dueEpochDay BETWEEN :fromDay AND :toDay ORDER BY dueEpochDay ASC, dueTimeMinutes ASC")
    fun observeBetween(fromDay: Long, toDay: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE dueEpochDay = :epochDay")
    suspend fun getForDay(epochDay: Long): List<TaskEntity>

    @Query("SELECT COUNT(*) FROM tasks WHERE title = :title AND dueEpochDay = :epochDay")
    suspend fun countSame(title: String, epochDay: Long): Int

    /** Pending tasks that want a reminder; used to restore alarms after a reboot. */
    @Query("SELECT * FROM tasks WHERE status = 'PENDING' AND dueTimeMinutes IS NOT NULL AND reminderMinutesBefore IS NOT NULL")
    suspend fun getReminderCandidates(): List<TaskEntity>

    /** Open tasks (pending or in progress) whose day has passed become MISSED (they can be rescheduled). */
    @Query("UPDATE tasks SET status = 'MISSED' WHERE status IN ('PENDING', 'IN_PROGRESS') AND dueEpochDay < :today")
    suspend fun markOverdueMissed(today: Long)

    // Subtasks
    @Insert
    suspend fun insertSubtask(subtask: SubtaskEntity): Long

    @Insert
    suspend fun insertSubtasks(subtasks: List<SubtaskEntity>)

    @Update
    suspend fun updateSubtask(subtask: SubtaskEntity)

    @Delete
    suspend fun deleteSubtask(subtask: SubtaskEntity)

    @Query("DELETE FROM subtasks WHERE taskId = :taskId")
    suspend fun deleteSubtasksFor(taskId: Long)

    @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY id ASC")
    fun observeSubtasks(taskId: Long): Flow<List<SubtaskEntity>>

    @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY id ASC")
    suspend fun getSubtasks(taskId: Long): List<SubtaskEntity>

    @Query("SELECT * FROM subtasks ORDER BY id ASC")
    fun observeAllSubtasks(): Flow<List<SubtaskEntity>>
}

@Dao
interface HabitDao {
    @Insert
    suspend fun insertHabit(habit: HabitEntity): Long

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Delete
    suspend fun deleteHabit(habit: HabitEntity)

    @Query("SELECT * FROM habits WHERE archived = 0 ORDER BY id ASC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: HabitLogEntity)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND epochDay = :epochDay")
    suspend fun deleteLog(habitId: Long, epochDay: Long)

    @Query("SELECT * FROM habit_logs WHERE epochDay BETWEEN :fromDay AND :toDay")
    fun observeLogsBetween(fromDay: Long, toDay: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId ORDER BY epochDay ASC")
    fun observeLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs ORDER BY epochDay ASC")
    fun observeAllLogs(): Flow<List<HabitLogEntity>>
}

@Dao
interface JournalDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: JournalEntryEntity)

    @Query("SELECT * FROM journal_entries WHERE epochDay = :epochDay LIMIT 1")
    fun observeByDay(epochDay: Long): Flow<JournalEntryEntity?>

    @Query("SELECT * FROM journal_entries ORDER BY epochDay DESC")
    fun observeAll(): Flow<List<JournalEntryEntity>>
}

@Dao
interface FocusDao {
    @Insert
    suspend fun insert(session: FocusSessionEntity)

    @Query("SELECT * FROM focus_sessions ORDER BY startedAtMillis DESC")
    fun observeAll(): Flow<List<FocusSessionEntity>>
}

@Dao
interface StatsDao {
    @Query("SELECT * FROM user_stats WHERE id = 1")
    fun observe(): Flow<UserStatsEntity?>

    @Query("UPDATE user_stats SET totalXp = MAX(0, totalXp + :delta) WHERE id = 1")
    suspend fun addXp(delta: Int)

    /** Returns -1 when the bonus for that day was already given. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBonus(bonus: DailyBonusEntity): Long

    @Query("SELECT epochDay FROM daily_bonus ORDER BY epochDay ASC")
    fun observeBonusDays(): Flow<List<Long>>
}
