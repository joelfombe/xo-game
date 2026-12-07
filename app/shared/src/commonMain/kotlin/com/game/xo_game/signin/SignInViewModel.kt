package com.game.xo_game.signin

import androidx.lifecycle.ViewModel
import com.game.xo_game.core.player.GuestNames
import com.game.xo_game.core.player.NameError
import com.game.xo_game.core.player.NameResult
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.profile.ProfileStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.random.Random

data class SignInUiState(
    val name: String,
    val avatar: Int = 0,
    val error: NameError? = null,
)

class SignInViewModel(
    private val store: ProfileStore,
    private val random: Random = Random.Default,
    initial: PlayerProfile? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(
        SignInUiState(name = initial?.name ?: GuestNames.random(random), avatar = initial?.avatar ?: 0),
    )
    val state: StateFlow<SignInUiState> = _state.asStateFlow()

    fun onNameChange(name: String) {
        _state.update { it.copy(name = name.take(GuestNames.MAX_INPUT_LENGTH), error = null) }
    }

    fun rollName() {
        _state.update { it.copy(name = GuestNames.random(random), error = null) }
    }

    fun pickAvatar(avatar: Int) {
        if (avatar !in PlayerProfile.AVATAR_RANGE) return
        _state.update { it.copy(avatar = avatar) }
    }

    fun submit(): PlayerProfile? {
        val current = _state.value
        return when (val result = GuestNames.normalize(current.name, random)) {
            is NameResult.Invalid -> {
                _state.update { it.copy(error = result.error) }
                null
            }
            is NameResult.Valid -> {
                val profile = PlayerProfile(result.name, current.avatar)
                store.save(profile)
                _state.update { it.copy(name = result.name, error = null) }
                profile
            }
        }
    }
}
