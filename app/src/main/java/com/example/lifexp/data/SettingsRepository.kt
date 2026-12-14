package com.example.lifexp.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Blocks on the Home screen that the person can show or hide in Profile. */
enum class HomeSection(val id: String, val label: String) {
    STATS("stats", "Stat tiles"),
    QUOTE("quote", "Daily quote")
}

/** Tiny settings store (name, theme, avatar, layout) on top of SharedPreferences. */
class SettingsRepository(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("lifexp_settings", Context.MODE_PRIVATE)

    private val _userName = MutableStateFlow(prefs.getString(KEY_NAME, DEFAULT_NAME) ?: DEFAULT_NAME)
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _darkTheme = MutableStateFlow(prefs.getBoolean(KEY_DARK, false))
    val darkTheme: StateFlow<Boolean> = _darkTheme.asStateFlow()

    fun setUserName(name: String) {
        val clean = name.trim().take(30).ifBlank { FALLBACK_NAME }
        prefs.edit().putString(KEY_NAME, clean).apply()
        _userName.value = clean
    }

    fun setDarkTheme(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK, enabled).apply()
        _darkTheme.value = enabled
    }

    private val _dailyEnabled = MutableStateFlow(prefs.getBoolean(KEY_DAILY_ON, false))
    val dailyReminderEnabled: StateFlow<Boolean> = _dailyEnabled.asStateFlow()

    private val _dailyHour = MutableStateFlow(prefs.getInt(KEY_DAILY_HOUR, 8))
    val dailyReminderHour: StateFlow<Int> = _dailyHour.asStateFlow()

    fun setDailyReminder(enabled: Boolean, hour: Int) {
        prefs.edit().putBoolean(KEY_DAILY_ON, enabled).putInt(KEY_DAILY_HOUR, hour).apply()
        _dailyEnabled.value = enabled
        _dailyHour.value = hour
    }

    // ---- appearance & layout ---------------------------------------------------

    /** Index into the app's accent colours. */
    private val _accent = MutableStateFlow(prefs.getInt(KEY_ACCENT, 0))
    val accent: StateFlow<Int> = _accent.asStateFlow()

    fun setAccent(index: Int) {
        prefs.edit().putInt(KEY_ACCENT, index).apply()
        _accent.value = index
    }

    /** An emoji used as the profile picture; empty means "use my initial". */
    private val _avatar = MutableStateFlow(prefs.getString(KEY_AVATAR, "") ?: "")
    val avatar: StateFlow<String> = _avatar.asStateFlow()

    fun setAvatar(emoji: String) {
        prefs.edit().putString(KEY_AVATAR, emoji).apply()
        _avatar.value = emoji
    }

    private val _hiddenSections = MutableStateFlow(
        prefs.getStringSet(KEY_HIDDEN_HOME, emptySet())?.toSet() ?: emptySet()
    )
    val hiddenHomeSections: StateFlow<Set<String>> = _hiddenSections.asStateFlow()

    fun setHomeSectionVisible(section: HomeSection, visible: Boolean) {
        val next = if (visible) _hiddenSections.value - section.id else _hiddenSections.value + section.id
        prefs.edit().putStringSet(KEY_HIDDEN_HOME, next).apply()
        _hiddenSections.value = next
    }

    /** Badge ids already celebrated, or null if the app has never recorded any yet. */
    fun seenBadges(): Set<String>? = prefs.getStringSet(KEY_SEEN_BADGES, null)?.toSet()

    fun setSeenBadges(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_SEEN_BADGES, ids).apply()
    }

    private companion object {
        const val KEY_SEEN_BADGES = "seen_badges"
        const val KEY_ACCENT = "accent"
        const val KEY_AVATAR = "avatar"
        const val KEY_HIDDEN_HOME = "hidden_home_sections"
        const val KEY_NAME = "user_name"
        const val KEY_DARK = "dark_theme"
        const val KEY_DAILY_ON = "daily_reminder_on"
        const val KEY_DAILY_HOUR = "daily_reminder_hour"
        const val DEFAULT_NAME = "" // empty = not set yet, so the welcome screen asks for it
        const val FALLBACK_NAME = "Friend"
    }
}
