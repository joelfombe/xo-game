package com.game.xo_game.local

import com.game.xo_game.core.engine.Board
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.series.GameEndReason
import com.game.xo_game.core.series.MoveTimeLimit
import com.game.xo_game.core.series.Seat
import com.game.xo_game.core.series.SeriesLength

data class LocalPlayer(
    val name: String,
    val avatar: Int,
    val mark: Mark,
    val wins: Int,
)

data class LocalMove(
    val number: Int,
    val mark: Mark,
    val cell: Int,
    val seat: Seat,
)

data class LocalGameResult(
    val gameNumber: Int,
    val winner: Seat?,
    val reason: GameEndReason,
)

data class LocalMatchUiState(
    val player1: LocalPlayer,
    val player2: LocalPlayer,
    val length: SeriesLength,
    val timeLimit: MoveTimeLimit,
    val tabletop: Boolean,
    val gameNumber: Int = 1,
    val cells: List<Mark?> = List(Board.CELL_COUNT) { null },
    val winningCells: Set<Int> = emptySet(),
    val turn: Seat? = null,
    val moves: List<LocalMove> = emptyList(),
    val draws: Int = 0,
    val secondsLeft: Int? = null,
    val canUndo: Boolean = false,
    val canRestart: Boolean = false,
    val lastGame: LocalGameResult? = null,
    val matchOver: Boolean = false,
    val matchWinner: Seat? = null,
) {
    fun player(seat: Seat): LocalPlayer = when (seat) {
        Seat.FIRST -> player1
        Seat.SECOND -> player2
    }
}

sealed interface LocalMatchEvent {
    data object Moved : LocalMatchEvent
    data object LowTime : LocalMatchEvent
    data class GameFinished(val winner: Seat?) : LocalMatchEvent
}
