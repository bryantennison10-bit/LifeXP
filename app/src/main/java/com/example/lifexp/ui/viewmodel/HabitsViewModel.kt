package com.example.lifexp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifexp.data.HabitRepository
import com.example.lifexp.data.local.HabitEntity
import com.example.lifexp.data.model.HabitMath
import com.example.lifexp.data.model.HabitUi
import com.example.lifexp.ui.util.todayEpochDay
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DayBar(val label: String, val fraction: Float, val isToday: Boolean)

data class HabitsUiState(
    val items: List<HabitUi> = emptyList(),
    val week: List<DayBar> = emptyList()
) {
    val doneToday: Int get() = items.count { it.doneToday }
}

class HabitsViewModel(private val repo: HabitRepository) : ViewModel() {

    val state: StateFlow<HabitsUiState> = combine(repo.habits, repo.logs) { habits, logs ->
        val today = todayEpochDay()
        val daysByHabit = logs.groupBy { it.habitId }
            .mapValues { entry -> entry.value.map { it.epochDay }.toSet() }

        val items = habits.map { h ->
            val days = daysByHabit[h.id].orEmpty()
            HabitUi(
                habit = h,
                doneDays = days,
                currentStreak = HabitMath.currentStreak(days, today),
                bestStreak = HabitMath.bestStreak(days),
                doneToday = today in days,
                last7 = (6 downTo 0).map { (today - it) in days }
            )
        }

        val week = (6 downTo 0).map { offset ->
            val day = today - offset
            val fraction = if (items.isEmpty()) 0f
            else items.count { day in it.doneDays }.toFloat() / items.size
            DayBar(
                label = LocalDate.ofEpochDay(day).dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                fraction = fraction,
                isToday = offset == 0
            )
        }
        HabitsUiState(items, week)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HabitsUiState())

    fun add(name: String, iconKey: String) {
        viewModelScope.launch { repo.add(name, iconKey) }
    }

    fun delete(habit: HabitEntity) {
        viewModelScope.launch { repo.delete(habit) }
    }

    fun setDone(habitId: Long, epochDay: Long, done: Boolean) {
        viewModelScope.launch { repo.setDone(habitId, epochDay, done) }
    }
}
