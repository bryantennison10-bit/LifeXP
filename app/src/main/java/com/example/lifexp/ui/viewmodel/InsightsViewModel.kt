package com.example.lifexp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifexp.data.FocusRepository
import com.example.lifexp.data.HabitRepository
import com.example.lifexp.data.JournalRepository
import com.example.lifexp.data.LifeXPRepository
import com.example.lifexp.data.local.FocusSessionEntity
import com.example.lifexp.data.local.HabitEntity
import com.example.lifexp.data.local.HabitLogEntity
import com.example.lifexp.data.local.JournalEntryEntity
import com.example.lifexp.data.local.TaskEntity
import com.example.lifexp.data.model.HabitMath
import com.example.lifexp.data.model.TaskCategory
import com.example.lifexp.data.model.TaskStatus
import com.example.lifexp.data.model.XpMath
import com.example.lifexp.ui.util.todayEpochDay
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.max
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class InsightRange(val label: String, val days: Int) {
    WEEK("7 days", 7),
    MONTH("30 days", 30)
}

/** One bar in a chart. [backFraction] is an optional lighter bar behind it (e.g. total vs done). */
data class ChartBar(
    val label: String,
    val fraction: Float,
    val backFraction: Float,
    val isToday: Boolean
)

data class CategoryStat(val category: TaskCategory, val count: Int)

data class HabitStat(
    val name: String,
    val doneDays: Int,
    val rate: Float,
    val streak: Int
)

data class InsightsState(
    val range: InsightRange = InsightRange.WEEK,
    // tasks
    val score: Int = 0,
    val totalTasks: Int = 0,
    val completedTasks: Int = 0,
    val missedTasks: Int = 0,
    val xpEarned: Int = 0,
    val taskBars: List<ChartBar> = emptyList(),
    val bestWeekday: String? = null,
    // level
    val totalXp: Int = 0,
    val level: Int = 1,
    // planned vs actual
    val plannedMinutes: Int = 0,
    val actualMinutes: Int = 0,
    val timedTaskCount: Int = 0,
    // categories
    val categories: List<CategoryStat> = emptyList(),
    // habits
    val habits: List<HabitStat> = emptyList(),
    // mood
    val avgMood: Float? = null,
    val moodEntries: Int = 0,
    val moodBars: List<ChartBar> = emptyList(),
    // focus
    val focusMinutes: Int = 0,
    val focusSessions: Int = 0,
    val focusBars: List<ChartBar> = emptyList()
)

class InsightsViewModel(
    taskRepo: LifeXPRepository,
    habitRepo: HabitRepository,
    journalRepo: JournalRepository,
    focusRepo: FocusRepository
) : ViewModel() {

    private val range = MutableStateFlow(InsightRange.WEEK)

    val state: StateFlow<InsightsState> = combine(
        combine(taskRepo.allTasks, habitRepo.habits, habitRepo.logs) { t, h, l -> Triple(t, h, l) },
        journalRepo.observeAll(),
        taskRepo.stats,
        range,
        focusRepo.sessions
    ) { (tasks, habits, logs), journal, stats, r, focus ->
        build(r, tasks, habits, logs, journal, focus, stats?.totalXp ?: 0)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InsightsState())

    fun setRange(newRange: InsightRange) {
        range.value = newRange
    }
}

private fun barLabel(range: InsightRange, index: Int, count: Int, epochDay: Long): String {
    val date = LocalDate.ofEpochDay(epochDay)
    return if (range == InsightRange.WEEK) {
        date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
    } else if (index % 5 == 0 || index == count - 1) {
        date.dayOfMonth.toString()
    } else ""
}

private fun build(
    range: InsightRange,
    tasks: List<TaskEntity>,
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    journal: List<JournalEntryEntity>,
    focus: List<FocusSessionEntity>,
    totalXp: Int
): InsightsState {
    val today = todayEpochDay()
    val from = today - range.days + 1
    val days = (from..today).toList()

    // ---- tasks ------------------------------------------------------------
    val window = tasks.filter { it.dueEpochDay in from..today }
    val completed = window.filter { it.status == TaskStatus.COMPLETED }
    val missed = window.count { it.status == TaskStatus.MISSED }
    val score = if (window.isEmpty()) 0 else completed.size * 100 / window.size

    val byDay = window.groupBy { it.dueEpochDay }
    val maxTotal = max(1, byDay.values.maxOfOrNull { it.size } ?: 1).toFloat()
    val taskBars = days.mapIndexed { i, d ->
        val list = byDay[d].orEmpty()
        ChartBar(
            label = barLabel(range, i, days.size, d),
            fraction = list.count { it.status == TaskStatus.COMPLETED } / maxTotal,
            backFraction = list.size / maxTotal,
            isToday = d == today
        )
    }

    val bestWeekday = completed
        .groupBy { LocalDate.ofEpochDay(it.dueEpochDay).dayOfWeek }
        .maxByOrNull { it.value.size }
        ?.key
        ?.getDisplayName(TextStyle.FULL, Locale.getDefault())

    // ---- planned vs actual ---------------------------------------------------
    val timed = completed.filter { it.plannedMinutes != null && it.actualMinutes != null }
    val planned = timed.sumOf { it.plannedMinutes ?: 0 }
    val actual = timed.sumOf { it.actualMinutes ?: 0 }

    // ---- categories -------------------------------------------------------------
    val categories = completed
        .groupBy { it.category }
        .map { CategoryStat(it.key, it.value.size) }
        .sortedByDescending { it.count }

    // ---- habits -----------------------------------------------------------------
    val daysByHabit = logs.groupBy { it.habitId }.mapValues { e -> e.value.map { it.epochDay }.toSet() }
    val habitStats = habits.map { h ->
        val set = daysByHabit[h.id].orEmpty()
        val done = set.count { it in from..today }
        HabitStat(
            name = h.name,
            doneDays = done,
            rate = done.toFloat() / range.days,
            streak = HabitMath.currentStreak(set, today)
        )
    }.sortedByDescending { it.rate }

    // ---- mood -------------------------------------------------------------------
    val moodByDay = journal.filter { it.epochDay in from..today }.associateBy { it.epochDay }
    val moodBars = days.mapIndexed { i, d ->
        ChartBar(
            label = barLabel(range, i, days.size, d),
            fraction = (moodByDay[d]?.mood ?: 0) / 5f,
            backFraction = 0f,
            isToday = d == today
        )
    }
    val avgMood = if (moodByDay.isEmpty()) null else moodByDay.values.map { it.mood }.average().toFloat()

    // ---- focus ------------------------------------------------------------------
    val focusInWindow = focus.filter { it.epochDay in from..today }
    val focusByDay = focusInWindow.groupBy { it.epochDay }.mapValues { e -> e.value.sumOf { it.durationMinutes } }
    val maxFocus = max(1, focusByDay.values.maxOrNull() ?: 1).toFloat()
    val focusBars = days.mapIndexed { i, d ->
        ChartBar(
            label = barLabel(range, i, days.size, d),
            fraction = (focusByDay[d] ?: 0) / maxFocus,
            backFraction = 0f,
            isToday = d == today
        )
    }

    return InsightsState(
        range = range,
        score = score,
        totalTasks = window.size,
        completedTasks = completed.size,
        missedTasks = missed,
        xpEarned = completed.sumOf { it.xpAwarded },
        taskBars = taskBars,
        bestWeekday = bestWeekday,
        totalXp = totalXp,
        level = XpMath.info(totalXp).level,
        plannedMinutes = planned,
        actualMinutes = actual,
        timedTaskCount = timed.size,
        categories = categories,
        habits = habitStats,
        avgMood = avgMood,
        moodEntries = moodByDay.size,
        moodBars = moodBars,
        focusMinutes = focusInWindow.sumOf { it.durationMinutes },
        focusSessions = focusInWindow.size,
        focusBars = focusBars
    )
}
