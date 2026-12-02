package com.game.xo_game.network

import com.russhwolf.settings.Settings

interface SessionStore {
    var token: String?
    fun clear()
}

class SettingsSessionStore(private val settings: Settings = Settings()) : SessionStore {
    override var token: String?
        get() = settings.getStringOrNull(KEY_TOKEN)
        set(value) = if (value == null) settings.remove(KEY_TOKEN) else settings.putString(KEY_TOKEN, value)

    override fun clear() = settings.remove(KEY_TOKEN)

    private companion object {
        const val KEY_TOKEN = "online.token"
    }
}
