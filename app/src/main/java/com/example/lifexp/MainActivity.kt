package com.example.lifexp

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import com.example.lifexp.ui.LifeXPApp
import com.example.lifexp.ui.WelcomeScreen
import com.example.lifexp.ui.theme.AppAccent
import com.example.lifexp.ui.theme.LifeXPTheme

class MainActivity : ComponentActivity() {

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* result not needed */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as LifeXPApplication
        val settings = app.settingsRepository

        // Alarms can be lost (reboot, update), so re-apply the daily reminder on every launch.
        app.reminderScheduler.applyDailyReminder(
            settings.dailyReminderEnabled.value,
            settings.dailyReminderHour.value
        )
        askForNotificationPermission()

        setContent {
            val dark by settings.darkTheme.collectAsState()
            val userName by settings.userName.collectAsState()
            val accentIndex by settings.accent.collectAsState()
            val accent = AppAccent.entries[accentIndex.coerceIn(0, AppAccent.entries.size - 1)]

            // Keep status/navigation bar icons readable in both themes.
            DisposableEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }

            LifeXPTheme(darkTheme = dark, accent = accent) {
                // No splash of our own: the system splash already shows the app icon once.
                if (userName.isBlank()) {
                    // First launch: ask for the name before showing the app.
                    WelcomeScreen(onContinue = settings::setUserName)
                } else {
                    LifeXPApp()
                }
            }
        }
    }

    private fun askForNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
