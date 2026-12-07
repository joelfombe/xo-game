package com.game.xo_game.online

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.game.xo_game.core.protocol.ClientMessage
import com.game.xo_game.feedback.GameCue
import com.game.xo_game.match.MatchUiState
import com.game.xo_game.match.Turn
import com.game.xo_game.network.OnlineClient
import com.game.xo_game.core.series.MoveTimeLimit
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class OnlineMatchViewModel(
    private val client: OnlineClient,
    private val tick: Duration = 200.milliseconds,
) : ViewModel() {
    private val _state = MutableStateFlow(onlineMatchUiState(client.state.value, client.now()))
    val state: StateFlow<MatchUiState?> = _state.asStateFlow()

    private val _cues = Channel<GameCue>(Channel.BUFFERED)
    val cues: Flow<GameCue> = _cues.receiveAsFlow()

    init {
        viewModelScope.launch {
            client.state.collect { refresh() }
        }
        viewModelScope.launch {
            while (true) {
                delay(tick)
                refresh()
            }
        }
    }

    fun play(cell: Int) {
        val current = _state.value ?: return
        if (current.turn == Turn.YOU && current.cells[cell] == null) client.send(ClientMessage.Move(cell))
    }

    fun resign() {
        client.send(ClientMessage.Resign)
    }

    fun leave() {
        if (_state.value?.isOver == false) client.send(ClientMessage.Leave)
    }

    private fun refresh() {
        val previous = _state.value
        val next = onlineMatchUiState(client.state.value, client.now())
        if (next == previous) return
        _state.value = next
        if (previous != null && next != null) cuesBetween(previous, next).forEach { _cues.trySend(it) }
    }
}

internal fun cuesBetween(previous: MatchUiState, next: MatchUiState): List<GameCue> = buildList {
    if (next.moves.size > previous.moves.size && next.moves.size - previous.moves.size <= 2) {
        next.moves.drop(previous.moves.size).forEach { add(GameCue.Move(it.mark, it.byYou)) }
    }
    if (next.rematchOffer != null && previous.rematchOffer == null) add(GameCue.RematchOffer)
    val outcome = next.result?.outcome.takeIf { previous.result == null && previous.gameOutcome == null }
        ?: next.gameOutcome.takeIf { previous.gameOutcome == null }
    outcome?.let { add(GameCue.GameOver(it)) }
    val seconds = next.secondsLeft
    if (next.turn == Turn.YOU && seconds != null && seconds != previous.secondsLeft && previous.turn == Turn.YOU) {
        when {
            seconds == MoveTimeLimit.LOW_TIME_SECONDS -> add(GameCue.LowTime)
            seconds in 1 until MoveTimeLimit.LOW_TIME_SECONDS -> add(GameCue.Tick)
        }
    }
}
