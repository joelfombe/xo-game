package com.game.xo_game.match

import com.game.xo_game.core.engine.GameStatus
import com.game.xo_game.core.series.GameEndReason
import com.game.xo_game.core.series.GameRecord
import com.game.xo_game.core.series.Seat
import com.game.xo_game.core.series.Series
import com.game.xo_game.core.series.SeriesStatus

internal fun Series.turnFor(you: Seat): Turn = when (turnSeat) {
    null -> Turn.NONE
    you -> Turn.YOU
    else -> Turn.OPPONENT
}

internal fun Series.moveEntries(you: Seat): List<MoveEntry> =
    game.moves.mapIndexed { index, move ->
        MoveEntry(number = index + 1, mark = move.mark, cell = move.cell, byYou = seatOf(move.mark) == you)
    }

internal fun Series.winningCells(): Set<Int> =
    (game.status as? GameStatus.Won)?.winningCells.orEmpty()

internal fun Series.hintCells(): Set<Int> {
    val seat = turnSeat ?: return emptySet()
    return game.board.winningMoves(markOf(seat))
}

internal fun List<GameRecord>.tallyFor(you: Seat): Tally = Tally(
    you = count { it.winner == you },
    draws = count { it.winner == null },
    opponent = count { it.winner == you.other },
)

internal fun Series.resultFor(you: Seat): MatchResult? {
    val record = when (val current = status) {
        SeriesStatus.Playing -> return null
        is SeriesStatus.GameFinished -> current.record
        is SeriesStatus.SeriesFinished -> {
            if (current.forfeitedBy != null) {
                return MatchResult(if (current.winner == you) Outcome.WIN else Outcome.LOSS, ResultReason.Resignation)
            }
            records.last()
        }
    }
    val outcome = when (record.winner) {
        null -> Outcome.DRAW
        you -> Outcome.WIN
        else -> Outcome.LOSS
    }
    val reason = when (record.reason) {
        GameEndReason.LINE -> (game.status as? GameStatus.Won)?.lines?.firstOrNull()
            ?.let { ResultReason.Line(it) } ?: ResultReason.BoardFull
        GameEndReason.DRAW -> ResultReason.BoardFull
        GameEndReason.RESIGNATION -> ResultReason.Resignation
        GameEndReason.TIMEOUT -> ResultReason.Timeout
    }
    return MatchResult(outcome, reason)
}
