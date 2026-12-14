package com.example.lifexp.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.lifexp.LifeXPApplication
import com.example.lifexp.data.model.TaskStatus
import com.example.lifexp.ui.util.formatTimeOfDay
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Runs [block] off the main thread while keeping the receiver alive until it finishes. */
private fun BroadcastReceiver.runAsync(context: Context, block: suspend (LifeXPApplication) -> Unit) {
    val app = context.applicationContext as LifeXPApplication
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try {
            block(app)
        } finally {
            pending.finish()
        }
    }
}

/** Fires before a task starts. Skips tasks that were completed or deleted in the meantime. */
class TaskReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, -1L)
        if (taskId < 0) return
        runAsync(context) { app ->
            val task = app.database.taskDao().getById(taskId) ?: return@runAsync
            if (task.status != TaskStatus.PENDING) return@runAsync

            val before = task.reminderMinutesBefore ?: 0
            val at = task.dueTimeMinutes?.let { formatTimeOfDay(it) }
            val text = when {
                at == null -> "Don't forget this one."
                before == 0 -> "It's time to start · $at"
                else -> "Starts in $before min · $at"
            }
            NotificationHelper.show(
                context = app,
                id = NotificationHelper.ID_TASK_BASE + taskId.toInt(),
                channel = NotificationHelper.CHANNEL_TASKS,
                title = "⏰ ${task.title}",
                text = text
            )
        }
    }
}

/** The daily "plan your day" nudge. Schedules tomorrow's one when it fires. */
class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runAsync(context) { app ->
            val settings = app.settingsRepository
            if (!settings.dailyReminderEnabled.value) return@runAsync

            val today = LocalDate.now().toEpochDay()
            val open = app.database.taskDao().getForDay(today)
                .count { it.status == TaskStatus.PENDING || it.status == TaskStatus.IN_PROGRESS }
            val text = if (open == 0) {
                "Plan your day: add your missions and start earning XP!"
            } else {
                "You have $open ${if (open == 1) "task" else "tasks"} to finish today. Let's go!"
            }
            NotificationHelper.show(
                context = app,
                id = NotificationHelper.ID_DAILY,
                channel = NotificationHelper.CHANNEL_DAILY,
                title = "Good day for a level-up 🚀",
                text = text
            )
            app.reminderScheduler.applyDailyReminder(true, settings.dailyReminderHour.value)
        }
    }
}

/** Tells you a focus session ended, even if the app is in the background. */
class FocusEndReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val minutes = intent.getIntExtra(ReminderScheduler.EXTRA_MINUTES, 0)
        NotificationHelper.show(
            context = context.applicationContext,
            id = NotificationHelper.ID_FOCUS,
            channel = NotificationHelper.CHANNEL_FOCUS,
            title = "Focus session complete 🎉",
            text = if (minutes > 0) "You focused for $minutes minutes. Time for a break!"
            else "Time for a break!"
        )
    }
}

/** Alarms are wiped on reboot and app updates, so put them back. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runAsync(context) { app ->
            app.reminderScheduler.rescheduleAll(app.database.taskDao().getReminderCandidates())
            app.reminderScheduler.applyDailyReminder(
                app.settingsRepository.dailyReminderEnabled.value,
                app.settingsRepository.dailyReminderHour.value
            )
        }
    }
}
