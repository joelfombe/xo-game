package com.game.xo_game.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.game.xo_game.core.bot.Difficulty
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.local.LocalMatchConfig
import com.game.xo_game.network.ConnectionStatus
import com.game.xo_game.ui.online.QuickMatchSearchOverlay
import com.game.xo_game.ui.bot.BotSetupOverlay
import com.game.xo_game.ui.local.LocalSetupOverlay

enum class HomeOverlay { None, BotSetup, LocalSetup }

class QuickMatchSearch(
    val since: Long?,
    val connection: ConnectionStatus,
    val now: () -> Long,
    val onStart: () -> Unit,
    val onCancel: () -> Unit,
)

@Composable
fun HomeDestination(
    profile: PlayerProfile,
    overlay: HomeOverlay,
    onOverlayChange: (HomeOverlay) -> Unit,
    onStartBotMatch: (Difficulty, Mark) -> Unit,
    onStartLocalMatch: (LocalMatchConfig) -> Unit,
    onOpenSettings: () -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
    search: QuickMatchSearch,
) {
    val actions = remember(onOverlayChange, onOpenSettings, onCreateRoom, onJoinRoom, search.onStart) {
        HomeActions(
            onBot = { onOverlayChange(HomeOverlay.BotSetup) },
            onLocal = { onOverlayChange(HomeOverlay.LocalSetup) },
            onSettings = onOpenSettings,
            onCreateRoom = onCreateRoom,
            onJoinRoom = onJoinRoom,
            onQuickMatch = search.onStart,
        )
    }
    val close = { onOverlayChange(HomeOverlay.None) }
    Box(Modifier.fillMaxSize()) {
        HomeScreen(profile = profile, actions = actions)
        BotSetupOverlay(
            visible = overlay == HomeOverlay.BotSetup,
            onDismiss = close,
            onStart = onStartBotMatch,
        )
        QuickMatchSearchOverlay(
            visible = search.since != null && overlay == HomeOverlay.None,
            searchingSince = search.since,
            now = search.now,
            connection = search.connection,
            onCancel = search.onCancel,
            onPlayBot = { onOverlayChange(HomeOverlay.BotSetup) },
        )
        LocalSetupOverlay(
            visible = overlay == HomeOverlay.LocalSetup,
            defaultPlayer1 = profile.shortName,
            onDismiss = close,
            onStart = onStartLocalMatch,
        )
    }
}
