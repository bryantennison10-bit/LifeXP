package com.example.lifexp.data

import com.example.lifexp.data.local.FocusSessionEntity
import com.example.lifexp.data.local.LifeXPDatabase
import com.example.lifexp.data.model.XpMath
import java.time.LocalDate

class FocusRepository(db: LifeXPDatabase) {
    private val dao = db.focusDao()
    private val statsDao = db.statsDao()

    val sessions = dao.observeAll()

    /** Saves a finished (or ended-early) session of [minutes] and awards XP for it. */
    suspend fun add(minutes: Int) {
        if (minutes < 1) return
        val now = System.currentTimeMillis()
        dao.insert(
            FocusSessionEntity(
                epochDay = LocalDate.now().toEpochDay(),
                durationMinutes = minutes,
                startedAtMillis = now - minutes * 60_000L
            )
        )
        statsDao.addXp(minutes * XpMath.FOCUS_XP_PER_MINUTE)
    }
}
