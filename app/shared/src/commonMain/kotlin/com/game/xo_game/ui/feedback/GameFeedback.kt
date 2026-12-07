package com.game.xo_game.ui.feedback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.game.xo_game.feedback.GameCue
import com.game.xo_game.feedback.sound
import com.game.xo_game.match.Outcome
import kotlinx.coroutines.flow.Flow

@Composable
fun GameFeedback(cues: Flow<GameCue>) {
    val haptics = LocalHapticFeedback.current
    val sounds = LocalSoundPlayer.current
    val settings by rememberUpdatedState(LocalUserSettings.current)
    LaunchedEffect(cues, haptics, sounds) {
        cues.collect { cue ->
            if (settings.vibration) cue.haptic()?.let(haptics::performHapticFeedback)
            if (settings.sound) sounds.play(cue.sound())
        }
    }
}

internal fun GameCue.haptic(): HapticFeedbackType? = when (this) {
    is GameCue.Move -> if (byYou) HapticFeedbackType.VirtualKey else null
    GameCue.Tick -> null
    GameCue.LowTime -> HapticFeedbackType.LongPress
    is GameCue.GameOver -> when (outcome) {
        Outcome.WIN -> HapticFeedbackType.Confirm
        Outcome.LOSS -> HapticFeedbackType.Reject
        Outcome.DRAW -> null
    }
    GameCue.RematchOffer -> HapticFeedbackType.LongPress
}
