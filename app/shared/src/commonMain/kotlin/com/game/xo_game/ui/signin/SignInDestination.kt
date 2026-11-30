package com.game.xo_game.ui.signin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.profile.ProfileStore
import com.game.xo_game.signin.SignInViewModel

@Composable
fun SignInDestination(store: ProfileStore, onSignedIn: (PlayerProfile) -> Unit) {
    val viewModel = viewModel { SignInViewModel(store) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onSignedIn) {
        SignInActions(
            onNameChange = viewModel::onNameChange,
            onRollName = viewModel::rollName,
            onPickAvatar = viewModel::pickAvatar,
            onSubmit = { viewModel.submit()?.let(onSignedIn) },
        )
    }
    SignInScreen(state, actions)
}
