package com.game.xo_game.local

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.game.xo_game.core.engine.GameStatus
import com.game.xo_game.core.series.MoveTimeLimit
import com.game.xo_game.core.series.Seat
import com.game.xo_game.core.series.Series
import com.game.xo_game.core.series.SeriesResult
import com.game.xo_game.core.series.SeriesStatus
import com.game.xo_game.feedback.GameCue
import com.game.xo_game.match.Outcome
import com.game.xo_game.match.hintCells
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class LocalMatchViewModel(
    private val config: LocalMatchConfig,
    private val random: Random = Random.Default,
    private val nextGameDelay: Duration = 1800.milliseconds,
) : ViewModel() {

    private var series = Series.start(
        length = config.length,
        firstXSeat = if (config.player1PlaysX) Seat.FIRST else Seat.SECOND,
    )
    private var secondsLeft: Int? = null
    private var timerJob: Job? = null
    private var nextGameJob: Job? = null

    private val _state = MutableStateFlow(render())
    val state: StateFlow<LocalMatchUiState> = _state.asStateFlow()

    private val _cues = Channel<GameCue>(Channel.BUFFERED)
    val cues: Flow<GameCue> = _cues.receiveAsFlow()

    init {
        startTurn()
    }

    fun play(cell: Int) {
        val seat = series.turnSeat ?: return
        val next = series.play(seat, cell) as? SeriesResult.Accepted ?: return
        _cues.trySend(GameCue.Move(series.markOf(seat), byYou = true))
        advance(next.series)
    }

    fun undo() {
        val previous = series.undo() ?: return
        series = previous
        startTurn()
    }

    fun restartGame() {
        if (series.status !is SeriesStatus.Playing || series.game.moves.isEmpty()) return
        series = series.restartGame()
        startTurn()
    }

    fun playAgain() {
        if (!series.isOver) return
        series = series.rematch()
        startTurn()
    }

    private fun advance(next: Series) {
        series = next
        when (val status = next.status) {
            SeriesStatus.Playing -> startTurn()
            is SeriesStatus.GameFinished -> {
                finishGame(status.record.winner)
                nextGameJob = viewModelScope.launch {
                    delay(nextGameDelay)
                    series = series.nextGame()
                    startTurn()
                }
            }
            is SeriesStatus.SeriesFinished -> finishGame(series.records.lastOrNull()?.winner)
        }
    }

    private fun finishGame(winner: Seat?) {
        stopTimer()
        publish()
        _cues.trySend(GameCue.GameOver(if (winner == null) Outcome.DRAW else Outcome.WIN))
    }

    private fun startTurn() {
        stopTimer()
        nextGameJob?.cancel()
        val limit = config.timeLimit.seconds
        if (limit != null && series.status is SeriesStatus.Playing) {
            secondsLeft = limit
            timerJob = viewModelScope.launch { countDown() }
        }
        publish()
    }

    private suspend fun countDown() {
        while (true) {
            delay(1.seconds)
            val left = (secondsLeft ?: return) - 1
            if (left <= 0) {
                secondsLeft = 0
                val next = series.timeout(random) as? SeriesResult.Accepted ?: return
                timerJob = null
                _cues.trySend(GameCue.Move(series.markOf(checkNotNull(series.turnSeat)), byYou = false))
                advance(next.series)
                return
            }
            secondsLeft = left
            when {
                left == MoveTimeLimit.LOW_TIME_SECONDS -> _cues.trySend(GameCue.LowTime)
                left < MoveTimeLimit.LOW_TIME_SECONDS -> _cues.trySend(GameCue.Tick)
            }
            publish()
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
        secondsLeft = null
    }

    private fun publish() {
        _state.value = render()
    }

    private fun render(): LocalMatchUiState {
        val current = series
        val score = current.score
        val lastRecord = current.records.lastOrNull()
        val showLastGame = current.status !is SeriesStatus.Playing
        val finished = current.status as? SeriesStatus.SeriesFinished
        return LocalMatchUiState(
            player1 = LocalPlayer(config.player1, LocalPlayers.PLAYER_1_AVATAR, current.markOf(Seat.FIRST), score.wins(Seat.FIRST)),
            player2 = LocalPlayer(config.player2, LocalPlayers.PLAYER_2_AVATAR, current.markOf(Seat.SECOND), score.wins(Seat.SECOND)),
            length = config.length,
            timeLimit = config.timeLimit,
            tabletop = config.tabletop,
            gameNumber = current.gameNumber,
            cells = current.game.board.toList(),
            winningCells = (current.game.status as? GameStatus.Won)?.winningCells.orEmpty(),
            hintCells = current.hintCells(),
            turn = current.turnSeat,
            moves = current.game.moves.mapIndexed { index, move ->
                LocalMove(index + 1, move.mark, move.cell, current.seatOf(move.mark))
            },
            draws = score.draws,
            secondsLeft = secondsLeft,
            canUndo = current.status is SeriesStatus.Playing && current.game.canUndo,
            canRestart = current.status is SeriesStatus.Playing && current.game.moves.isNotEmpty(),
            lastGame = if (showLastGame && lastRecord != null) {
                LocalGameResult(current.records.size, lastRecord.winner, lastRecord.reason)
            } else {
                null
            },
            matchOver = finished != null,
            matchWinner = finished?.winner,
        )
    }
}
