package com.game.xo_game.feedback

import com.game.xo_game.core.engine.Mark
import com.game.xo_game.match.Outcome

sealed interface GameCue {
    data class Move(val mark: Mark, val byYou: Boolean) : GameCue
    data object Tick : GameCue
    data object LowTime : GameCue
    data class GameOver(val outcome: Outcome) : GameCue
    data object RematchOffer : GameCue
}
