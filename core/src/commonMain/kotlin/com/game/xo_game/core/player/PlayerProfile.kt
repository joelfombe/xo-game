package com.game.xo_game.core.player

data class PlayerProfile(val name: String, val avatar: Int) {
    init {
        require(name.isNotBlank()) { "Player name must not be blank" }
        require(avatar in AVATAR_RANGE) { "Avatar must be in $AVATAR_RANGE, got $avatar" }
    }

    val shortName: String get() = name.substringBefore('#').ifBlank { name }

    companion object {
        const val AVATAR_COUNT = 5
        val AVATAR_RANGE: IntRange = 0 until AVATAR_COUNT
    }
}
