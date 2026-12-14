package com.example.lifexp.ui.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun todayEpochDay(): Long = LocalDate.now().toEpochDay()

/** 9:05 AM style label for minutes-from-midnight. */
fun formatTimeOfDay(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    val suffix = if (h < 12) "AM" else "PM"
    val h12 = if (h % 12 == 0) 12 else h % 12
    return "%d:%02d %s".format(h12, m, suffix)
}

fun millisToMinutesOfDay(millis: Long): Int {
    val t = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalTime()
    return t.hour * 60 + t.minute
}

/** 90 -> "1h 30m", 120 -> "2h", 45 -> "45m". */
fun formatDuration(minutes: Int): String = when {
    minutes < 60 -> "${minutes}m"
    minutes % 60 == 0 -> "${minutes / 60}h"
    else -> "${minutes / 60}h ${minutes % 60}m"
}

private val shortDay = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())

fun dayLabel(epochDay: Long): String {
    val today = todayEpochDay()
    return when (epochDay) {
        today -> "Today"
        today + 1 -> "Tomorrow"
        today - 1 -> "Yesterday"
        else -> LocalDate.ofEpochDay(epochDay).format(shortDay)
    }
}

fun headerDate(): String =
    LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH)).uppercase()

fun greetingForNow(): String {
    val hour = java.time.LocalTime.now().hour
    return when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
}
