package com.game.xo_game.feedback

import com.game.xo_game.core.engine.Mark
import com.game.xo_game.match.Outcome
import kotlin.test.Test
import kotlin.test.assertEquals

class SoundTest {
    @Test
    fun everyMoveSoundsByMark() {
        assertEquals(Sound.MOVE_X, GameCue.Move(Mark.X, byYou = false).sound())
        assertEquals(Sound.MOVE_O, GameCue.Move(Mark.O, byYou = true).sound())
    }

    @Test
    fun theEndOfAGameSoundsByOutcome() {
        assertEquals(Sound.WIN, GameCue.GameOver(Outcome.WIN).sound())
        assertEquals(Sound.LOSE, GameCue.GameOver(Outcome.LOSS).sound())
        assertEquals(Sound.DRAW, GameCue.GameOver(Outcome.DRAW).sound())
    }

    @Test
    fun soundFilesLiveInComposeResources() {
        assertEquals("files/sounds/low_time.wav", Sound.LOW_TIME.path)
    }
}
