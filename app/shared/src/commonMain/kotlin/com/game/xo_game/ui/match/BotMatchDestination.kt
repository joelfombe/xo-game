package com.game.xo_game.ui.match

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.game.xo_game.core.bot.Difficulty
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.match.BotMatchViewModel
import com.game.xo_game.match.Outcome

@Composable
fun BotMatchDestination(
    profile: PlayerProfile,
    difficulty: Difficulty,
    yourFirstMark: Mark,
    onExit: () -> Unit,
    onNewMatch: () -> Unit,
    onFinished: (Outcome) -> Unit = {},
) {
    val viewModel = viewModel { BotMatchViewModel(profile, difficulty, yourFirstMark, onFinished = onFinished) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onExit, onNewMatch) {
        MatchActions(
            onCell = viewModel::play,
            onResign = viewModel::resign,
            onLeave = {
                viewModel.leave()
                onExit()
            },
            onRematch = viewModel::rematch,
            onNewMatch = onNewMatch,
            onHome = onExit,
        )
    }
    MatchScreen(state = state, cues = viewModel.cues, actions = actions)
}
