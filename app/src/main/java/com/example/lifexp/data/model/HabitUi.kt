package com.example.lifexp.data.model

import com.example.lifexp.data.local.HabitEntity

/** A habit with everything the UI needs, precomputed. */
data class HabitUi(
    val habit: HabitEntity,
    val doneDays: Set<Long>,
    val currentStreak: Int,
    val bestStreak: Int,
    val doneToday: Boolean,
    /** Oldest to newest: the last 7 days, ending today. */
    val last7: List<Boolean>
)

object HabitMath {
    /** Consecutive days ending today (or yesterday, if today isn't done yet). */
    fun currentStreak(days: Set<Long>, today: Long): Int {
        var d = if (today in days) today else today - 1
        var n = 0
        while (d in days) {
            n++
            d--
        }
        return n
    }

    fun bestStreak(days: Set<Long>): Int {
        if (days.isEmpty()) return 0
        val sorted = days.sorted()
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            run = if (sorted[i] == sorted[i - 1] + 1) run + 1 else 1
            if (run > best) best = run
        }
        return best
    }
}
