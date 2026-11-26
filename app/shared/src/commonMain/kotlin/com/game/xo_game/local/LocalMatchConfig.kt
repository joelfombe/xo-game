package com.game.xo_game.local

import com.game.xo_game.core.series.MoveTimeLimit
import com.game.xo_game.core.series.SeriesLength

data class LocalMatchConfig(
    val player1: String,
    val player2: String,
    val player1PlaysX: Boolean = true,
    val length: SeriesLength = SeriesLength.SINGLE_GAME,
    val timeLimit: MoveTimeLimit = MoveTimeLimit.LOCAL_DEFAULT,
    val tabletop: Boolean = false,
) {
    init {
        require(timeLimit in MoveTimeLimit.LOCAL_OPTIONS) { "Local matches do not offer $timeLimit" }
    }
}

object LocalPlayers {
    const val MAX_LENGTH = 12
    const val PLAYER_1 = "Player 1"
    const val PLAYER_2 = "Player 2"
    const val PLAYER_1_AVATAR = 0
    const val PLAYER_2_AVATAR = 3

    fun limit(input: String): String = input.replace('\n', ' ').take(MAX_LENGTH)

    fun resolve(input: String, fallback: String): String =
        input.trim().replace(Whitespace, " ").ifEmpty { fallback }

    private val Whitespace = Regex("\\s+")
}
