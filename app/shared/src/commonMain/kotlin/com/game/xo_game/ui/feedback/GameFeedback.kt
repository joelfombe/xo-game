package com.game.xo_game.ui.feedback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.game.xo_game.feedback.GameCue
import com.game.xo_game.match.Outcome
import kotlinx.coroutines.flow.Flow

@Composable
fun GameFeedback(cues: Flow<GameCue>) {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(cues, haptics) {
        cues.collect { cue ->
            cue.haptic()?.let(haptics::performHapticFeedback)
        }
    }
}

internal fun GameCue.haptic(): HapticFeedbackType? = when (this) {
    is GameCue.Move -> if (byYou) HapticFeedbackType.VirtualKey else null
    GameCue.LowTime -> HapticFeedbackType.LongPress
    is GameCue.GameOver -> when (outcome) {
        Outcome.WIN -> HapticFeedbackType.Confirm
        Outcome.LOSS -> HapticFeedbackType.Reject
        Outcome.DRAW -> null
    }
    GameCue.RematchOffer -> HapticFeedbackType.LongPress
}
