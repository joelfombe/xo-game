package com.game.xo_game.settings

import com.russhwolf.settings.Settings

interface Preferences {
    var soundEnabled: Boolean
    fun clear()
}

class SettingsPreferences(private val settings: Settings = Settings()) : Preferences {
    override var soundEnabled: Boolean
        get() = settings.getBoolean(KEY_SOUND, true)
        set(value) = settings.putBoolean(KEY_SOUND, value)

    override fun clear() {
        settings.remove(KEY_SOUND)
    }

    private companion object {
        const val KEY_SOUND = "prefs.sound"
    }
}
