package com.example.lifexp.notifications

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper

/**
 * Keeps the app alive while a focus session runs, so the timer isn't killed when the
 * screen turns off. It shows a live countdown notification and stops itself when the
 * session is due to end (or when the timer is paused or reset).
 */
class FocusService : Service() {

    private val handler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val endAt = intent?.getLongExtra(EXTRA_END_AT, 0L) ?: 0L
        val minutes = intent?.getIntExtra(ReminderScheduler.EXTRA_MINUTES, 0) ?: 0
        val notification = NotificationHelper.focusRunning(this, minutes, endAt)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NotificationHelper.ID_FOCUS_RUNNING,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NotificationHelper.ID_FOCUS_RUNNING, notification)
        }

        // Stop on our own shortly after the session ends.
        handler.removeCallbacksAndMessages(null)
        val delay = (endAt - System.currentTimeMillis()).coerceAtLeast(0L) + 2_000L
        handler.postDelayed({
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }, delay)

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    companion object {
        const val EXTRA_END_AT = "end_at"
    }
}
