package com.game.xo_game.navigation

import com.game.xo_game.core.bot.Difficulty
import com.game.xo_game.core.engine.Mark
import kotlinx.serialization.Serializable

@Serializable
data class BotMatchRoute(val difficulty: String, val mark: String) {
    constructor(difficulty: Difficulty, mark: Mark) : this(difficulty.name, mark.name)

    val parsedDifficulty: Difficulty get() = Difficulty.valueOf(difficulty)
    val parsedMark: Mark get() = Mark.valueOf(mark)
}

@Serializable
data object BotSetupRoute
