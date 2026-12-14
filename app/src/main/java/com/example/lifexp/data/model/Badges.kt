package com.example.lifexp.data.model

/** An achievement. Unlock state is derived from existing data, so nothing extra is stored. */
data class Badge(
    val id: String,
    val emoji: String,
    val title: String,
    val description: String,
    /** Already capped at [target]. */
    val progress: Int,
    val target: Int
) {
    val unlocked: Boolean get() = progress >= target
}

data class BadgeInputs(
    val tasksCompleted: Int = 0,
    val perfectDays: Int = 0,
    val bestHabitStreak: Int = 0,
    val level: Int = 1,
    val focusMinutes: Int = 0,
    val journalEntries: Int = 0
)

object Badges {
    fun evaluate(i: BadgeInputs): List<Badge> = listOf(
        badge("first_step", "🌱", "First Step", "Complete your first task", i.tasksCompleted, 1),
        badge("task_master", "✅", "Task Master", "Complete 50 tasks", i.tasksCompleted, 50),
        badge("centurion", "💯", "Centurion", "Complete 100 tasks", i.tasksCompleted, 100),
        badge("perfect_day", "🌟", "Perfect Day", "Finish every task in a day", i.perfectDays, 1),
        badge("perfect_week", "🏆", "Perfect Week", "Have 7 perfect days", i.perfectDays, 7),
        badge("streak_7", "🔥", "Week Warrior", "Reach a 7-day habit streak", i.bestHabitStreak, 7),
        badge("streak_30", "⚡", "Unstoppable", "Reach a 30-day habit streak", i.bestHabitStreak, 30),
        badge("level_5", "🚀", "Rising Star", "Reach level 5", i.level, 5),
        badge("level_10", "👑", "Legend", "Reach level 10", i.level, 10),
        badge("focus_1h", "🎯", "In the Zone", "Focus for 1 hour in total", i.focusMinutes, 60),
        badge("focus_5h", "🧠", "Deep Worker", "Focus for 5 hours in total", i.focusMinutes, 300),
        badge("journal_1", "📖", "Dear Diary", "Write your first journal entry", i.journalEntries, 1),
        badge("journal_7", "✍️", "Reflective", "Write 7 journal entries", i.journalEntries, 7)
    )

    private fun badge(
        id: String,
        emoji: String,
        title: String,
        description: String,
        value: Int,
        target: Int
    ) = Badge(id, emoji, title, description, value.coerceIn(0, target), target)
}
