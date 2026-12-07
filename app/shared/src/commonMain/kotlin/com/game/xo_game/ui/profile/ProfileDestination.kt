package com.game.xo_game.ui.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.core.protocol.ClientMessage
import com.game.xo_game.network.ConnectionStatus
import com.game.xo_game.network.OnlineClient
import com.game.xo_game.profile.BotHistory
import com.game.xo_game.profile.historyRows
import kotlin.time.Clock

@Composable
fun ProfileDestination(client: OnlineClient, profile: PlayerProfile, botHistory: BotHistory, onBack: () -> Unit) {
    LaunchedEffect(client) { client.connect() }
    val online by client.state.collectAsStateWithLifecycle()
    LaunchedEffect(online.connection) {
        if (online.connection == ConnectionStatus.CONNECTED) client.send(ClientMessage.GetProfile)
    }
    val botGames = remember(botHistory) { botHistory.load() }
    val view = online.profileView
    val state = ProfileUiState(
        profile = profile,
        stats = view?.stats,
        connection = online.connection,
        history = historyRows(view, botGames, Clock.System.now().toEpochMilliseconds()),
    )
    ProfileScreen(
        state = state,
        onBack = {
            if (online.searchingSince == null && online.room == null && online.match == null) client.disconnect()
            onBack()
        },
    )
}
