package com.example.lifexp.data

import com.example.lifexp.data.local.DailyBonusEntity
import com.example.lifexp.data.local.FocusSessionEntity
import com.example.lifexp.data.local.HabitEntity
import com.example.lifexp.data.local.HabitLogEntity
import com.example.lifexp.data.local.JournalEntryEntity
import com.example.lifexp.data.local.LifeXPDatabase
import com.example.lifexp.data.local.TaskEntity
import com.example.lifexp.data.model.Priority
import com.example.lifexp.data.model.TaskCategory
import com.example.lifexp.data.model.TaskStatus
import com.example.lifexp.data.model.XpMath
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Debug helper: fills the app with realistic sample data so every screen,
 * chart and badge can be tried without typing everything in by hand.
 * Only reachable from the "Developer tools" card in Profile on debug builds.
 */
object SampleData {

    private class T(
        val dayOffset: Int,
        val title: String,
        val category: TaskCategory,
        val priority: Priority,
        val timeMinutes: Int?,
        val planned: Int?,
        val actual: Int?,
        val status: TaskStatus
    )

    private val DONE = TaskStatus.COMPLETED
    private val MISSED = TaskStatus.MISSED
    private val PENDING = TaskStatus.PENDING

    private val tasks = listOf(
        T(-6, "Morning run", TaskCategory.FITNESS, Priority.MEDIUM, 390, 30, 35, DONE),
        T(-6, "Read 20 pages", TaskCategory.LEARNING, Priority.LOW, 1260, 30, 25, DONE),
        T(-5, "Team standup", TaskCategory.WORK, Priority.MEDIUM, 600, 15, 20, DONE),
        T(-5, "Prepare report", TaskCategory.WORK, Priority.HIGH, 840, 90, 120, DONE),
        T(-5, "Meditate", TaskCategory.HEALTH, Priority.LOW, 420, 10, 10, DONE),
        T(-4, "Gym", TaskCategory.FITNESS, Priority.HIGH, 1080, 60, 55, DONE),
        T(-4, "Grocery shopping", TaskCategory.PERSONAL, Priority.LOW, null, 40, 45, DONE),
        T(-3, "Online course", TaskCategory.LEARNING, Priority.MEDIUM, 1200, 60, 50, DONE),
        T(-3, "Call parents", TaskCategory.PERSONAL, Priority.LOW, null, null, null, MISSED),
        T(-3, "Pay bills", TaskCategory.PERSONAL, Priority.MEDIUM, null, null, null, DONE),
        T(-2, "Project work", TaskCategory.WORK, Priority.HIGH, 600, 120, 100, DONE),
        T(-2, "Yoga", TaskCategory.HEALTH, Priority.LOW, 450, 20, 20, DONE),
        T(-1, "Write blog post", TaskCategory.LEARNING, Priority.MEDIUM, 1140, 45, null, MISSED),
        T(-1, "Morning run", TaskCategory.FITNESS, Priority.MEDIUM, 390, 30, 30, DONE),
        T(-1, "Review notes", TaskCategory.LEARNING, Priority.LOW, 1260, 20, 15, DONE),
        T(0, "Plan the week", TaskCategory.WORK, Priority.MEDIUM, 540, 30, 25, DONE),
        T(0, "Gym", TaskCategory.FITNESS, Priority.HIGH, 1080, 60, null, PENDING),
        T(0, "Read 20 pages", TaskCategory.LEARNING, Priority.LOW, 1260, 30, null, PENDING),
        T(1, "Dentist appointment", TaskCategory.HEALTH, Priority.MEDIUM, 900, null, null, PENDING),
        T(2, "Submit assignment", TaskCategory.LEARNING, Priority.HIGH, 1020, 90, null, PENDING),
        T(3, "Plan weekend trip", TaskCategory.PERSONAL, Priority.LOW, null, null, null, PENDING)
    )

    /** Replaces everything in the app with sample data. */
    suspend fun load(db: LifeXPDatabase) = withContext(Dispatchers.IO) {
        clearInternal(db)
        val today = LocalDate.now().toEpochDay()
        val zone = ZoneId.systemDefault()
        var xp = 0

        // ---- tasks ----
        for (t in tasks) {
            val day = today + t.dayOffset
            val dayStartMillis = LocalDate.ofEpochDay(day).atStartOfDay(zone).toInstant().toEpochMilli()
            val completed = t.status == DONE
            db.taskDao().insert(
                TaskEntity(
                    title = t.title,
                    category = t.category,
                    priority = t.priority,
                    dueEpochDay = day,
                    dueTimeMinutes = t.timeMinutes,
                    status = t.status,
                    plannedMinutes = t.planned,
                    actualMinutes = if (completed) t.actual else null,
                    completedAtMillis = if (completed) dayStartMillis + (t.timeMinutes ?: 720) * 60_000L else null,
                    xpAwarded = if (completed) t.priority.xp else 0,
                    createdAtMillis = dayStartMillis - 86_400_000L
                )
            )
            if (completed) xp += t.priority.xp
        }

        // Days where every task is done earn the daily bonus.
        tasks.groupBy { it.dayOffset }
            .filterValues { list -> list.all { it.status == DONE } }
            .keys
            .forEach { offset ->
                db.statsDao().insertBonus(DailyBonusEntity(today + offset))
                xp += XpMath.DAILY_BONUS_XP
            }

        // ---- habits ----
        fun habitDays(vararg offsets: Int) = offsets.toList()
        val habits = listOf(
            "Drink water" to ("water" to habitDays(-9, -8, -7, -6, -5, -4, -3, -2, -1, 0)),
            "Exercise" to ("exercise" to habitDays(-6, -5, -4, -2, -1, 0)),
            "Read a book" to ("star" to habitDays(-4, -3, -2, -1, 0)),
            "Meditate" to ("star" to habitDays(-1, 0))
        )
        for ((name, pair) in habits) {
            val (icon, days) = pair
            val id = db.habitDao().insertHabit(
                HabitEntity(name = name, iconKey = icon, createdAtMillis = System.currentTimeMillis() - 10 * 86_400_000L)
            )
            days.forEach { offset ->
                db.habitDao().upsertLog(HabitLogEntity(habitId = id, epochDay = today + offset))
                xp += XpMath.HABIT_XP
            }
        }

        // ---- journal ----
        val moods = listOf(-6 to 4, -5 to 3, -4 to 5, -3 to 4, -2 to 2, -1 to 4, 0 to 3)
        for ((offset, mood) in moods) {
            db.journalDao().upsert(
                JournalEntryEntity(
                    epochDay = today + offset,
                    didToday = "Worked through my tasks and stayed on track.",
                    learned = "Small steps every day add up.",
                    wentWell = "Finished the important things first.",
                    wentWrong = if (mood <= 2) "Felt low on energy." else "Lost some time on my phone.",
                    improveTomorrow = "Start earlier and plan the day.",
                    mood = mood
                )
            )
            xp += XpMath.JOURNAL_XP
        }

        // ---- focus sessions ----
        val sessions = listOf(-5 to 25, -4 to 45, -3 to 25, -2 to 60, -1 to 25, -1 to 15, 0 to 25)
        for ((offset, minutes) in sessions) {
            val day = today + offset
            val startMillis = LocalDate.ofEpochDay(day).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
            db.focusDao().insert(
                FocusSessionEntity(epochDay = day, durationMinutes = minutes, startedAtMillis = startMillis)
            )
            xp += minutes * XpMath.FOCUS_XP_PER_MINUTE
        }

        db.statsDao().addXp(xp)
    }

    /** Deletes everything and restores the single stats row the app relies on. */
    suspend fun clear(db: LifeXPDatabase) = withContext(Dispatchers.IO) { clearInternal(db) }

    private fun clearInternal(db: LifeXPDatabase) {
        db.clearAllTables()
        db.openHelper.writableDatabase.execSQL(
            "INSERT OR IGNORE INTO user_stats (id, totalXp) VALUES (1, 0)"
        )
    }
}
