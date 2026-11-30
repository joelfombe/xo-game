package com.game.xo_game.feedback

import com.game.xo_game.core.engine.Mark
import com.game.xo_game.match.Outcome

enum class Sound(fileName: String) {
    MOVE_X("move_x"),
    MOVE_O("move_o"),
    WIN("win"),
    LOSE("lose"),
    DRAW("draw"),
    TICK("tick"),
    LOW_TIME("low_time"),
    REMATCH("rematch");

    val path: String = "files/sounds/$fileName.wav"
}

fun GameCue.sound(): Sound = when (this) {
    is GameCue.Move -> if (mark == Mark.X) Sound.MOVE_X else Sound.MOVE_O
    GameCue.Tick -> Sound.TICK
    GameCue.LowTime -> Sound.LOW_TIME
    is GameCue.GameOver -> when (outcome) {
        Outcome.WIN -> Sound.WIN
        Outcome.LOSS -> Sound.LOSE
        Outcome.DRAW -> Sound.DRAW
    }
    GameCue.RematchOffer -> Sound.REMATCH
}
