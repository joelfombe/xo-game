package com.game.xo_game.profile

import com.game.xo_game.core.player.GuestNames
import com.game.xo_game.core.player.NameResult
import com.game.xo_game.core.player.PlayerProfile
import com.russhwolf.settings.Settings

interface ProfileStore {
    fun load(): PlayerProfile?
    fun save(profile: PlayerProfile)
    fun clear()
}

class SettingsProfileStore(private val settings: Settings = Settings()) : ProfileStore {

    override fun load(): PlayerProfile? {
        val name = settings.getStringOrNull(KEY_NAME) ?: return null
        val avatar = settings.getIntOrNull(KEY_AVATAR) ?: return null
        val valid = GuestNames.normalize(name) as? NameResult.Valid ?: return null
        if (valid.name != name || avatar !in PlayerProfile.AVATAR_RANGE) return null
        return PlayerProfile(name, avatar)
    }

    override fun save(profile: PlayerProfile) {
        settings.putString(KEY_NAME, profile.name)
        settings.putInt(KEY_AVATAR, profile.avatar)
    }

    override fun clear() {
        settings.remove(KEY_NAME)
        settings.remove(KEY_AVATAR)
    }

    private companion object {
        const val KEY_NAME = "profile.name"
        const val KEY_AVATAR = "profile.avatar"
    }
}
