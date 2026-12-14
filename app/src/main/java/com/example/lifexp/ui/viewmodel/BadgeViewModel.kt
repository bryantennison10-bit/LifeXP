package com.example.lifexp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifexp.data.FocusRepository
import com.example.lifexp.data.HabitRepository
import com.example.lifexp.data.JournalRepository
import com.example.lifexp.data.LifeXPRepository
import com.example.lifexp.data.SettingsRepository
import com.example.lifexp.data.model.Badge
import com.example.lifexp.data.model.BadgeInputs
import com.example.lifexp.data.model.Badges
import com.example.lifexp.data.model.HabitMath
import com.example.lifexp.data.model.TaskStatus
import com.example.lifexp.data.model.XpMath
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Watches every badge app-wide and queues a celebration for each one that unlocks.
 * Badges that were already unlocked when this feature first runs are marked as seen
 * silently, so existing progress doesn't trigger a flood of pop-ups.
 */
class BadgeViewModel(
    taskRepo: LifeXPRepository,
    habitRepo: HabitRepository,
    journalRepo: JournalRepository,
    focusRepo: FocusRepository,
    private val settings: SettingsRepository
) : ViewModel() {

    private val queue = MutableStateFlow<List<Badge>>(emptyList())

    /** The badge to celebrate right now, or null. */
    val current: StateFlow<Badge?> = MutableStateFlow<Badge?>(null).also { out ->
        viewModelScope.launch {
            queue.collect { out.value = it.firstOrNull() }
        }
    }.asStateFlow()

    private val seen = settings.seenBadges()?.toMutableSet()
    private var firstRunDone = seen != null
    private val known = seen ?: mutableSetOf()

    init {
        viewModelScope.launch {
            combine(
                combine(taskRepo.allTasks, taskRepo.stats, taskRepo.bonusDays) { t, s, b -> Triple(t, s, b) },
                combine(habitRepo.logs, journalRepo.observeAll(), focusRepo.sessions) { l, j, f -> Triple(l, j, f) }
            ) { (tasks, stats, bonusDays), (logs, journal, focus) ->
                val level = XpMath.info(stats?.totalXp ?: 0).level
                val bestStreak = logs
                    .groupBy { it.habitId }
                    .maxOfOrNull { e -> HabitMath.bestStreak(e.value.map { it.epochDay }.toSet()) } ?: 0
                Badges.evaluate(
                    BadgeInputs(
                        tasksCompleted = tasks.count { it.status == TaskStatus.COMPLETED },
                        perfectDays = bonusDays.size,
                        bestHabitStreak = bestStreak,
                        level = level,
                        focusMinutes = focus.sumOf { it.durationMinutes },
                        journalEntries = journal.size
                    )
                )
            }.collect { badges -> onBadges(badges) }
        }
    }

    private fun onBadges(badges: List<Badge>) {
        val unlocked = badges.filter { it.unlocked }
        if (!firstRunDone) {
            known.addAll(unlocked.map { it.id })
            settings.setSeenBadges(known.toSet())
            firstRunDone = true
            return
        }
        val queuedIds = queue.value.map { it.id }.toSet()
        val fresh = unlocked.filter { it.id !in known && it.id !in queuedIds }
        if (fresh.isNotEmpty()) queue.value = queue.value + fresh
    }

    /** Called when the person closes the pop-up. */
    fun dismiss() {
        val badge = queue.value.firstOrNull() ?: return
        known.add(badge.id)
        settings.setSeenBadges(known.toSet())
        queue.value = queue.value.drop(1)
    }
}
