package com.example.lifexp.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.ui.graphics.vector.ImageVector

/** The 5 tabs shown in the bottom bar. */
enum class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    Home("home", "Home", Icons.Rounded.Home),
    Focus("focus", "Focus", Icons.Rounded.Timer),
    Habits("habits", "Habits", Icons.Rounded.Repeat),
    Journal("journal", "Journal", Icons.Rounded.AutoStories),
    Insights("insights", "Insights", Icons.Rounded.Insights)
}

/** Screens opened from elsewhere (no bottom-bar tab). */
object Routes {
    const val CALENDAR = "calendar"
    const val PROFILE = "profile"
    const val FOCUS = "focus"
    const val HABIT_DETAIL = "habit/{id}"
    fun habitDetail(id: Long) = "habit/$id"
}
