package com.example.lifexp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifexp.data.FocusRepository
import com.example.lifexp.data.HabitRepository
import com.example.lifexp.data.HomeSection
import com.example.lifexp.data.JournalRepository
import com.example.lifexp.data.LifeXPRepository
import com.example.lifexp.data.SettingsRepository
import com.example.lifexp.data.model.Badge
import com.example.lifexp.data.model.BadgeInputs
import com.example.lifexp.data.model.Badges
import com.example.lifexp.data.model.HabitMath
import com.example.lifexp.data.model.LevelInfo
import com.example.lifexp.data.model.TaskStatus
import com.example.lifexp.data.model.XpMath
import com.example.lifexp.notifications.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class ProfileUiState(
    val name: String = "",
    val avatar: String = "",
    val accentIndex: Int = 0,
    val hiddenSections: Set<String> = emptySet(),
    val darkTheme: Boolean = false,
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 8,
    val level: LevelInfo = LevelInfo(1, 0, XpMath.needed(1)),
    val totalXp: Int = 0,
    val tasksCompleted: Int = 0,
    val focusMinutes: Int = 0,
    val bestStreak: Int = 0,
    val journalEntries: Int = 0,
    val badges: List<Badge> = emptyList()
) {
    val unlockedCount: Int get() = badges.count { it.unlocked }
}

private data class Prefs(
    val name: String,
    val dark: Boolean,
    val dailyEnabled: Boolean,
    val dailyHour: Int
)

private data class Look(
    val avatar: String,
    val accentIndex: Int,
    val hidden: Set<String>
)

class ProfileViewModel(
    taskRepo: LifeXPRepository,
    habitRepo: HabitRepository,
    journalRepo: JournalRepository,
    focusRepo: FocusRepository,
    private val settings: SettingsRepository,
    private val scheduler: ReminderScheduler
) : ViewModel() {

    val state: StateFlow<ProfileUiState> = combine(
        combine(taskRepo.allTasks, taskRepo.stats, taskRepo.bonusDays) { t, s, b -> Triple(t, s, b) },
        combine(habitRepo.logs, journalRepo.observeAll(), focusRepo.sessions) { l, j, f -> Triple(l, j, f) },
        combine(
            settings.userName,
            settings.darkTheme,
            settings.dailyReminderEnabled,
            settings.dailyReminderHour
        ) { n, d, e, h -> Prefs(n, d, e, h) },
        combine(
            settings.avatar,
            settings.accent,
            settings.hiddenHomeSections
        ) { a, c, h -> Look(a, c, h) }
    ) { (tasks, stats, bonusDays), (logs, journal, focus), prefs, look ->
        val totalXp = stats?.totalXp ?: 0
        val level = XpMath.info(totalXp)
        val completed = tasks.count { it.status == TaskStatus.COMPLETED }
        val focusMinutes = focus.sumOf { it.durationMinutes }
        val bestStreak = logs
            .groupBy { it.habitId }
            .maxOfOrNull { e -> HabitMath.bestStreak(e.value.map { it.epochDay }.toSet()) } ?: 0

        ProfileUiState(
            name = prefs.name,
            avatar = look.avatar,
            accentIndex = look.accentIndex,
            hiddenSections = look.hidden,
            darkTheme = prefs.dark,
            dailyReminderEnabled = prefs.dailyEnabled,
            dailyReminderHour = prefs.dailyHour,
            level = level,
            totalXp = totalXp,
            tasksCompleted = completed,
            focusMinutes = focusMinutes,
            bestStreak = bestStreak,
            journalEntries = journal.size,
            badges = Badges.evaluate(
                BadgeInputs(
                    tasksCompleted = completed,
                    perfectDays = bonusDays.size,
                    bestHabitStreak = bestStreak,
                    level = level.level,
                    focusMinutes = focusMinutes,
                    journalEntries = journal.size
                )
            )
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun setName(name: String) = settings.setUserName(name)

    fun setDarkTheme(enabled: Boolean) = settings.setDarkTheme(enabled)

    fun setAccent(index: Int) = settings.setAccent(index)

    fun setAvatar(emoji: String) = settings.setAvatar(emoji)

    fun setHomeSectionVisible(section: HomeSection, visible: Boolean) =
        settings.setHomeSectionVisible(section, visible)

    fun setDailyReminder(enabled: Boolean, hour: Int) {
        settings.setDailyReminder(enabled, hour)
        scheduler.applyDailyReminder(enabled, hour)
    }
}
