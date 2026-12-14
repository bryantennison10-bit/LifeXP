package com.example.lifexp

import android.app.Application
import com.example.lifexp.data.FocusRepository
import com.example.lifexp.data.HabitRepository
import com.example.lifexp.data.JournalRepository
import com.example.lifexp.data.LifeXPRepository
import com.example.lifexp.data.SettingsRepository
import com.example.lifexp.data.local.LifeXPDatabase
import com.example.lifexp.notifications.NotificationHelper
import com.example.lifexp.notifications.ReminderScheduler

class LifeXPApplication : Application() {
    val database: LifeXPDatabase by lazy { LifeXPDatabase.build(this) }
    val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(this) }
    val repository: LifeXPRepository by lazy { LifeXPRepository(database, reminderScheduler) }
    val habitRepository: HabitRepository by lazy { HabitRepository(database) }
    val journalRepository: JournalRepository by lazy { JournalRepository(database) }
    val focusRepository: FocusRepository by lazy { FocusRepository(database) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
    }
}
