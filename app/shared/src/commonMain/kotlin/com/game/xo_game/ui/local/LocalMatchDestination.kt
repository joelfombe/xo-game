package com.game.xo_game.ui.local

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.game.xo_game.local.LocalMatchConfig
import com.game.xo_game.local.LocalMatchViewModel

@Composable
fun LocalMatchDestination(
    config: LocalMatchConfig,
    onChangePlayers: () -> Unit,
    onHome: () -> Unit,
) {
    val viewModel = viewModel { LocalMatchViewModel(config) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onChangePlayers, onHome) {
        LocalMatchActions(
            onCell = viewModel::play,
            onUndo = viewModel::undo,
            onRestart = viewModel::restartGame,
            onPlayAgain = viewModel::playAgain,
            onChangePlayers = onChangePlayers,
            onHome = onHome,
        )
    }
    LocalMatchScreen(state = state, events = viewModel.events, actions = actions)
}
