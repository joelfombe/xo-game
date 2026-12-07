package com.game.xo_game.match

import com.game.xo_game.core.engine.Board
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.engine.WinLine
import com.game.xo_game.core.protocol.Reaction

enum class Outcome { WIN, LOSS, DRAW }

sealed interface ResultReason {
    data class Line(val line: WinLine) : ResultReason
    data object BoardFull : ResultReason
    data object Resignation : ResultReason
    data object Timeout : ResultReason
    data object Left : ResultReason
    data object Disconnected : ResultReason
}

data class RematchOffer(val name: String, val avatar: Int, val secondsLeft: Int, val totalSeconds: Int)

data class ConnectionNotice(val opponentName: String?, val secondsLeft: Int?, val totalSeconds: Int)

enum class Turn { YOU, OPPONENT, NONE }

data class PlayerCard(
    val name: String,
    val detail: String,
    val avatar: Int,
    val mark: Mark,
)

data class MoveEntry(
    val number: Int,
    val mark: Mark,
    val cell: Int,
    val byYou: Boolean,
)

data class Tally(val you: Int, val draws: Int, val opponent: Int) {
    companion object {
        val ZERO = Tally(0, 0, 0)
    }
}

data class MatchResult(
    val outcome: Outcome,
    val reason: ResultReason,
)

data class MatchUiState(
    val title: String,
    val subtitle: String,
    val you: PlayerCard,
    val opponent: PlayerCard,
    val opponentShortName: String,
    val cells: List<Mark?> = List(Board.CELL_COUNT) { null },
    val winningCells: Set<Int> = emptySet(),
    val hintCells: Set<Int> = emptySet(),
    val turn: Turn = Turn.NONE,
    val moves: List<MoveEntry> = emptyList(),
    val tally: Tally = Tally.ZERO,
    val result: MatchResult? = null,
    val canResign: Boolean = false,
    val canRematch: Boolean = true,
    val gameNote: String? = null,
    val gameOutcome: Outcome? = null,
    val secondsLeft: Int? = null,
    val totalSeconds: Int? = null,
    val connectionNotice: ConnectionNotice? = null,
    val rematchWaiting: Boolean = false,
    val rematchNote: String? = null,
    val rematchOffer: RematchOffer? = null,
    val reactions: List<Reaction> = emptyList(),
    val opponentReaction: Reaction? = null,
    val yourReaction: Reaction? = null,
) {
    val isOver: Boolean get() = result != null
}
