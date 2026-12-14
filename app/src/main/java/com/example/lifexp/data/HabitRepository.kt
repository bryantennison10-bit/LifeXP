package com.example.lifexp.data

import com.example.lifexp.data.local.HabitEntity
import com.example.lifexp.data.local.HabitLogEntity
import com.example.lifexp.data.local.LifeXPDatabase
import com.example.lifexp.data.model.XpMath
import kotlinx.coroutines.flow.first

class HabitRepository(db: LifeXPDatabase) {
    private val dao = db.habitDao()
    private val statsDao = db.statsDao()

    val habits = dao.observeHabits()
    val logs = dao.observeAllLogs()

    suspend fun add(name: String, iconKey: String) {
        dao.insertHabit(HabitEntity(name = name.trim(), iconKey = iconKey))
    }

    suspend fun delete(habit: HabitEntity) = dao.deleteHabit(habit)

    /** Ticking a habit gives XP; un-ticking takes the same XP back. */
    suspend fun setDone(habitId: Long, epochDay: Long, done: Boolean) {
        val alreadyDone = dao.observeLogsForHabit(habitId).first().any { it.epochDay == epochDay }
        if (done && !alreadyDone) {
            dao.upsertLog(HabitLogEntity(habitId = habitId, epochDay = epochDay))
            statsDao.addXp(XpMath.HABIT_XP)
        } else if (!done && alreadyDone) {
            dao.deleteLog(habitId, epochDay)
            statsDao.addXp(-XpMath.HABIT_XP)
        }
    }
}
