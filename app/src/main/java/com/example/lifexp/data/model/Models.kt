package com.example.lifexp.data.model

import com.example.lifexp.data.local.SubtaskEntity
import com.example.lifexp.data.local.TaskEntity

/** A task together with its subtasks, as shown in the UI. */
data class TaskItem(
    val task: TaskEntity,
    val subtasks: List<SubtaskEntity>
)

/** Subtask as edited in the task sheet (not yet saved). */
data class SubtaskDraft(
    val title: String,
    val done: Boolean = false
)

data class LevelInfo(
    val level: Int,
    val xpIntoLevel: Int,
    val xpForNext: Int
)

object XpMath {
    const val DAILY_BONUS_XP = 100

    /** XP for ticking a habit on a day (taken back if you un-tick it). */
    const val HABIT_XP = 10

    /** XP for the first journal entry of a day. */
    const val JOURNAL_XP = 20

    /** XP per full minute of a saved focus session. */
    const val FOCUS_XP_PER_MINUTE = 1

    /** XP required to go from [level] to level + 1. */
    fun needed(level: Int): Int = 200 + (level - 1) * 50

    fun info(totalXp: Int): LevelInfo {
        var level = 1
        var remaining = totalXp
        var need = needed(level)
        while (remaining >= need) {
            remaining -= need
            level++
            need = needed(level)
        }
        return LevelInfo(level, remaining, need)
    }
}
