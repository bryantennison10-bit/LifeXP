package com.example.lifexp.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.lifexp.data.model.Priority
import com.example.lifexp.data.model.Recurrence
import com.example.lifexp.data.model.TaskCategory
import com.example.lifexp.data.model.TaskStatus

/**
 * Dates are stored as epoch-day (LocalDate.toEpochDay()) and times as
 * minutes-from-midnight, so "tasks for a day" queries stay simple.
 */
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val category: TaskCategory = TaskCategory.PERSONAL,
    val priority: Priority = Priority.MEDIUM,
    val dueEpochDay: Long,
    val dueTimeMinutes: Int? = null,
    val recurrence: Recurrence = Recurrence.NONE,
    val status: TaskStatus = TaskStatus.PENDING,
    // Planned vs Actual
    val plannedMinutes: Int? = null,
    val actualMinutes: Int? = null,
    val completedAtMillis: Long? = null,
    /** Minutes before due time to notify; null = no reminder. */
    val reminderMinutesBefore: Int? = null,
    val xpAwarded: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId")]
)
data class SubtaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val title: String,
    val done: Boolean = false
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Key that the UI maps to an icon (e.g. "water", "exercise"). */
    val iconKey: String = "star",
    val targetPerWeek: Int = 7,
    val archived: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "habit_logs",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["habitId", "epochDay"], unique = true)]
)
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val epochDay: Long,
    val note: String = ""
)

@Entity(
    tableName = "journal_entries",
    indices = [Index(value = ["epochDay"], unique = true)]
)
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val didToday: String = "",
    val learned: String = "",
    val wentWell: String = "",
    val wentWrong: String = "",
    val improveTomorrow: String = "",
    /** 1 (awful) .. 5 (amazing) */
    val mood: Int = 3,
    /** Absolute paths of photos copied into app storage, separated by newline. */
    val photoUris: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val durationMinutes: Int,
    val startedAtMillis: Long = System.currentTimeMillis()
)

/** Single-row table (id is always 1). */
@Entity(tableName = "user_stats")
data class UserStatsEntity(
    @PrimaryKey val id: Int = 1,
    val totalXp: Int = 0
)

/** One row per day the +100 XP "all tasks done" bonus was already given. */
@Entity(tableName = "daily_bonus")
data class DailyBonusEntity(
    @PrimaryKey val epochDay: Long
)
