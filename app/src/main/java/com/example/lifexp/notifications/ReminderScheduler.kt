package com.example.lifexp.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.lifexp.data.local.TaskEntity
import com.example.lifexp.data.model.TaskStatus
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Sets and cancels the app's alarms: task reminders, the daily nudge and the
 * "focus session finished" alert. Alarms are exact when Android allows it and
 * otherwise fire a little late, which is fine for reminders.
 */
class ReminderScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarms = appContext.getSystemService(AlarmManager::class.java)

    // ---- task reminders ------------------------------------------------------

    /** (Re)schedules a task's reminder, or removes it when the task no longer needs one. */
    fun schedule(task: TaskEntity) {
        cancel(task.id)
        val before = task.reminderMinutesBefore ?: return
        val time = task.dueTimeMinutes ?: return
        if (task.status != TaskStatus.PENDING) return

        val triggerAt = LocalDate.ofEpochDay(task.dueEpochDay)
            .atStartOfDay()
            .plusMinutes((time - before).toLong())
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        if (triggerAt <= System.currentTimeMillis()) return

        setAlarm(
            triggerAt,
            broadcast(TaskReminderReceiver::class.java, task.id.toInt(), taskId = task.id)!!
        )
    }

    fun cancel(taskId: Long) {
        broadcast(
            TaskReminderReceiver::class.java,
            taskId.toInt(),
            taskId = taskId,
            create = false
        )?.let {
            alarms.cancel(it)
            it.cancel()
        }
    }

    fun rescheduleAll(tasks: List<TaskEntity>) = tasks.forEach(::schedule)

    // ---- daily reminder ---------------------------------------------------

    /** Schedules the next daily nudge at [hour]:00, or removes it when [enabled] is false. */
    fun applyDailyReminder(enabled: Boolean, hour: Int) {
        val pending = broadcast(DailyReminderReceiver::class.java, REQUEST_DAILY)!!
        alarms.cancel(pending)
        if (!enabled) return

        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(hour, 0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        setAlarm(next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), pending)
    }

    // ---- focus timer -------------------------------------------------------------

    fun scheduleFocusEnd(triggerAtMillis: Long, minutes: Int) {
        setAlarm(
            triggerAtMillis,
            broadcast(FocusEndReceiver::class.java, REQUEST_FOCUS, minutes = minutes)!!
        )
        startFocusService(triggerAtMillis, minutes)
    }

    fun cancelFocusEnd() {
        broadcast(FocusEndReceiver::class.java, REQUEST_FOCUS)?.let {
            alarms.cancel(it)
            it.cancel()
        }
        appContext.stopService(Intent(appContext, FocusService::class.java))
    }

    /** Keeps the process alive and shows a countdown while the session runs. */
    private fun startFocusService(endAtMillis: Long, minutes: Int) {
        val intent = Intent(appContext, FocusService::class.java)
            .putExtra(FocusService.EXTRA_END_AT, endAtMillis)
            .putExtra(EXTRA_MINUTES, minutes)
        try {
            ContextCompat.startForegroundService(appContext, intent)
        } catch (_: Exception) {
            // The timer still works without the service; it just isn't protected in the background.
        }
    }

    // ---- internals ------------------------------------------------------------------

    private fun broadcast(
        receiver: Class<*>,
        requestCode: Int,
        taskId: Long = -1L,
        minutes: Int = 0,
        create: Boolean = true
    ): PendingIntent? {
        val intent = Intent(appContext, receiver)
            .putExtra(EXTRA_TASK_ID, taskId)
            .putExtra(EXTRA_MINUTES, minutes)
        val flags = PendingIntent.FLAG_IMMUTABLE or
            if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE
        return PendingIntent.getBroadcast(appContext, requestCode, intent, flags)
    }

    private fun setAlarm(triggerAtMillis: Long, pending: PendingIntent) {
        val canBeExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
        try {
            if (canBeExact) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            } else {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        } catch (_: SecurityException) {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
    }

    companion object {
        const val EXTRA_TASK_ID = "task_id"
        const val EXTRA_MINUTES = "minutes"

        // Task alarms use the task id as request code (always positive); fixed alarms use negatives.
        private const val REQUEST_DAILY = -1
        private const val REQUEST_FOCUS = -2
    }
}
