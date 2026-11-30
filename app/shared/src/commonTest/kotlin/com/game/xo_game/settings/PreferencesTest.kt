package com.game.xo_game.settings

import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PreferencesTest {
    @Test
    fun soundIsOnByDefaultAndRemembered() {
        val settings = MapSettings()
        assertTrue(SettingsPreferences(settings).soundEnabled)
        SettingsPreferences(settings).soundEnabled = false
        assertFalse(SettingsPreferences(settings).soundEnabled)
    }

    @Test
    fun clearingRestoresTheDefaults() {
        val preferences = SettingsPreferences(MapSettings())
        preferences.soundEnabled = false
        preferences.clear()
        assertTrue(preferences.soundEnabled)
    }
}
