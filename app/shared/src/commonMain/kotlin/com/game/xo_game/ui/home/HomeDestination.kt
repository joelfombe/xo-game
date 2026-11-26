package com.game.xo_game.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.game.xo_game.core.bot.Difficulty
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.ui.bot.BotSetupOverlay

@Composable
fun HomeDestination(
    profile: PlayerProfile,
    botSetupVisible: Boolean,
    onBotSetupVisibleChange: (Boolean) -> Unit,
    onStartBotMatch: (Difficulty, Mark) -> Unit,
) {
    val actions = remember(onBotSetupVisibleChange) {
        HomeActions(onBot = { onBotSetupVisibleChange(true) })
    }
    Box(Modifier.fillMaxSize()) {
        HomeScreen(profile = profile, actions = actions)
        BotSetupOverlay(
            visible = botSetupVisible,
            onDismiss = { onBotSetupVisibleChange(false) },
            onStart = onStartBotMatch,
        )
    }
}
