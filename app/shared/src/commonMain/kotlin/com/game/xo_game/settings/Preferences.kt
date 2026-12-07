package com.game.xo_game.settings

import com.russhwolf.settings.Settings

enum class ThemeMode { LIGHT, DARK, SYSTEM }

enum class AppLanguage { ENGLISH, PORTUGUESE }

data class UserSettings(
    val sound: Boolean = true,
    val vibration: Boolean = true,
    val hints: Boolean = false,
    val notifications: Boolean = false,
    val theme: ThemeMode = ThemeMode.LIGHT,
    val language: AppLanguage = AppLanguage.ENGLISH,
)

interface Preferences {
    fun load(): UserSettings
    fun save(settings: UserSettings)
    fun clear()
}

class SettingsPreferences(private val settings: Settings = Settings()) : Preferences {
    override fun load(): UserSettings {
        val defaults = UserSettings()
        return UserSettings(
            sound = settings.getBoolean(KEY_SOUND, defaults.sound),
            vibration = settings.getBoolean(KEY_VIBRATION, defaults.vibration),
            hints = settings.getBoolean(KEY_HINTS, defaults.hints),
            notifications = settings.getBoolean(KEY_NOTIFICATIONS, defaults.notifications),
            theme = enumOrDefault(settings.getStringOrNull(KEY_THEME), defaults.theme),
            language = enumOrDefault(settings.getStringOrNull(KEY_LANGUAGE), defaults.language),
        )
    }

    override fun save(settings: UserSettings) {
        this.settings.putBoolean(KEY_SOUND, settings.sound)
        this.settings.putBoolean(KEY_VIBRATION, settings.vibration)
        this.settings.putBoolean(KEY_HINTS, settings.hints)
        this.settings.putBoolean(KEY_NOTIFICATIONS, settings.notifications)
        this.settings.putString(KEY_THEME, settings.theme.name)
        this.settings.putString(KEY_LANGUAGE, settings.language.name)
    }

    override fun clear() {
        KEYS.forEach(settings::remove)
    }

    private companion object {
        const val KEY_SOUND = "prefs.sound"
        const val KEY_VIBRATION = "prefs.vibration"
        const val KEY_HINTS = "prefs.hints"
        const val KEY_NOTIFICATIONS = "prefs.notifications"
        const val KEY_THEME = "prefs.theme"
        const val KEY_LANGUAGE = "prefs.language"
        val KEYS = listOf(KEY_SOUND, KEY_VIBRATION, KEY_HINTS, KEY_NOTIFICATIONS, KEY_THEME, KEY_LANGUAGE)
    }
}

private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name == name } ?: default
