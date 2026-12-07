package com.game.xo_game.navigation

import com.game.xo_game.core.bot.Difficulty
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.series.MoveTimeLimit
import com.game.xo_game.core.series.SeriesLength
import com.game.xo_game.local.LocalMatchConfig
import kotlinx.serialization.Serializable

@Serializable
data class BotMatchRoute(val difficulty: String, val mark: String) {
    constructor(difficulty: Difficulty, mark: Mark) : this(difficulty.name, mark.name)

    val parsedDifficulty: Difficulty get() = Difficulty.valueOf(difficulty)
    val parsedMark: Mark get() = Mark.valueOf(mark)
}

@Serializable
data object HomeRoute

@Serializable
data object SettingsRoute

@Serializable
data object ProfileRoute

@Serializable
data object CreateRoomRoute

@Serializable
data object JoinRoomRoute

@Serializable
data object RoomRoute

@Serializable
data object OnlineMatchRoute

@Serializable
data class LocalMatchRoute(
    val player1: String,
    val player2: String,
    val player1PlaysX: Boolean,
    val length: String,
    val timeLimit: String,
    val tabletop: Boolean,
) {
    constructor(config: LocalMatchConfig) : this(
        player1 = config.player1,
        player2 = config.player2,
        player1PlaysX = config.player1PlaysX,
        length = config.length.name,
        timeLimit = config.timeLimit.name,
        tabletop = config.tabletop,
    )

    val config: LocalMatchConfig
        get() = LocalMatchConfig(
            player1 = player1,
            player2 = player2,
            player1PlaysX = player1PlaysX,
            length = SeriesLength.valueOf(length),
            timeLimit = MoveTimeLimit.valueOf(timeLimit),
            tabletop = tabletop,
        )
}
