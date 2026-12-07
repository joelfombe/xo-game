package com.game.xo_game.ui.feedback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import com.game.xo_game.feedback.Sound
import com.game.xo_game.settings.UserSettings

fun interface SoundPlayer {
    fun play(sound: Sound)
}

val LocalSoundPlayer = staticCompositionLocalOf { SoundPlayer { } }

val LocalUserSettings = compositionLocalOf { UserSettings() }

@Composable
internal expect fun rememberPlatformSoundPlayer(): SoundPlayer
