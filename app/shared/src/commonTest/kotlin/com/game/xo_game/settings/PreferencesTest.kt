package com.game.xo_game.settings

import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals

class PreferencesTest {
    @Test
    fun defaultsAreUsedUntilSomethingIsSaved() {
        assertEquals(UserSettings(), SettingsPreferences(MapSettings()).load())
    }

    @Test
    fun everySettingIsRemembered() {
        val settings = MapSettings()
        val chosen = UserSettings(
            sound = false,
            vibration = false,
            hints = true,
            notifications = true,
            theme = ThemeMode.DARK,
            language = AppLanguage.PORTUGUESE,
        )
        SettingsPreferences(settings).save(chosen)
        assertEquals(chosen, SettingsPreferences(settings).load())
    }

    @Test
    fun clearRestoresTheDefaults() {
        val preferences = SettingsPreferences(MapSettings())
        preferences.save(UserSettings(sound = false, theme = ThemeMode.SYSTEM))
        preferences.clear()
        assertEquals(UserSettings(), preferences.load())
    }

    @Test
    fun unknownStoredValuesFallBackToDefaults() {
        val settings = MapSettings()
        settings.putString("prefs.theme", "NEON")
        assertEquals(ThemeMode.LIGHT, SettingsPreferences(settings).load().theme)
    }
}
