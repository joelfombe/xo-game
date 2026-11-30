package com.game.xo_game.ui.feedback

import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.feedback.GameCue
import com.game.xo_game.match.Outcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GameFeedbackTest {
    @Test
    fun onlyYourOwnMovesVibrate() {
        assertEquals(HapticFeedbackType.VirtualKey, GameCue.Move(Mark.X, byYou = true).haptic())
        assertNull(GameCue.Move(Mark.O, byYou = false).haptic())
    }

    @Test
    fun winsAndLossesVibrateButDrawsDoNot() {
        assertEquals(HapticFeedbackType.Confirm, GameCue.GameOver(Outcome.WIN).haptic())
        assertEquals(HapticFeedbackType.Reject, GameCue.GameOver(Outcome.LOSS).haptic())
        assertNull(GameCue.GameOver(Outcome.DRAW).haptic())
    }

    @Test
    fun lowTimeAndRematchOffersPulse() {
        assertEquals(HapticFeedbackType.LongPress, GameCue.LowTime.haptic())
        assertEquals(HapticFeedbackType.LongPress, GameCue.RematchOffer.haptic())
    }
}
