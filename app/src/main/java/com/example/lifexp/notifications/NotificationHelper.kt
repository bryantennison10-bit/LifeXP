package com.example.lifexp.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.lifexp.MainActivity
import com.example.lifexp.R

object NotificationHelper {
    const val CHANNEL_TASKS = "task_reminders"
    const val CHANNEL_DAILY = "daily_reminder"
    const val CHANNEL_FOCUS = "focus_timer"
    const val CHANNEL_FOCUS_RUNNING = "focus_running"

    const val ID_DAILY = 1
    const val ID_FOCUS = 2
    const val ID_FOCUS_RUNNING = 3
    const val ID_TASK_BASE = 10_000

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_TASKS, "Task reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Reminders before your tasks start"
                },
                NotificationChannel(CHANNEL_DAILY, "Daily reminder", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "A daily nudge to plan your day"
                },
                NotificationChannel(CHANNEL_FOCUS, "Focus timer", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Tells you when a focus session ends"
                },
                NotificationChannel(CHANNEL_FOCUS_RUNNING, "Focus session running", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Shows the countdown while a focus session is running"
                }
            )
        )
    }

    /** The ongoing countdown notification shown while the focus service runs. */
    fun focusRunning(context: Context, minutes: Int, endAtMillis: Long): Notification {
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(context, CHANNEL_FOCUS_RUNNING)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Focus session running")
            .setContentText(if (minutes > 0) "$minutes-minute session" else "Stay focused")
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setWhen(endAtMillis)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .build()
    }

    /** Shows a notification that opens the app when tapped. Silently skipped without permission. */
    fun show(context: Context, id: Int, channel: String, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            // The full-colour app icon; the small icon above can only be a one-colour shape.
            .setLargeIcon(BitmapFactory.decodeResource(context.resources, R.drawable.ic_launcher_art))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // Permission was revoked between the check and the call; nothing to do.
        }
    }
}
