package com.game.xo_game.core.series

import com.game.xo_game.core.engine.GameState
import com.game.xo_game.core.engine.GameStatus
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.engine.MoveError
import com.game.xo_game.core.engine.MoveResult
import kotlin.random.Random

class Series private constructor(
    val length: SeriesLength,
    val records: List<GameRecord>,
    val game: GameState,
    val xSeat: Seat,
    val status: SeriesStatus,
    private val consecutiveTimeouts: Map<Seat, Int>,
) {

    val score: SeriesScore = SeriesScore.of(records)

    val gameNumber: Int
        get() = if (status is SeriesStatus.Playing) records.size + 1 else records.size

    val turnSeat: Seat?
        get() = if (status is SeriesStatus.Playing) game.turn?.let(::seatOf) else null

    val isOver: Boolean
        get() = status is SeriesStatus.SeriesFinished

    fun markOf(seat: Seat): Mark = if (seat == xSeat) Mark.X else Mark.O

    fun seatOf(mark: Mark): Seat = if (mark == Mark.X) xSeat else xSeat.other

    fun timeoutsInARow(seat: Seat): Int = consecutiveTimeouts[seat] ?: 0

    fun play(seat: Seat, cell: Int): SeriesResult {
        if (status !is SeriesStatus.Playing) return SeriesResult.Rejected(MoveError.GAME_OVER)
        if (turnSeat != seat) return SeriesResult.Rejected(MoveError.NOT_YOUR_TURN)
        return when (val result = game.play(cell)) {
            is MoveResult.Rejected -> SeriesResult.Rejected(result.error)
            is MoveResult.Accepted -> SeriesResult.Accepted(afterMove(result.state, consecutiveTimeouts - seat))
        }
    }

    fun timeout(random: Random): SeriesResult {
        if (status !is SeriesStatus.Playing) return SeriesResult.Rejected(MoveError.GAME_OVER)
        val seat = checkNotNull(turnSeat)
        val count = timeoutsInARow(seat) + 1
        if (count >= MAX_TIMEOUTS_IN_A_ROW) {
            return SeriesResult.Accepted(endGame(winner = seat.other, reason = GameEndReason.TIMEOUT))
        }
        val cell = game.board.emptyCells.random(random)
        val next = (game.play(cell) as MoveResult.Accepted).state
        return SeriesResult.Accepted(afterMove(next, consecutiveTimeouts + (seat to count)))
    }

    fun resign(seat: Seat): SeriesResult {
        if (status !is SeriesStatus.Playing) return SeriesResult.Rejected(MoveError.GAME_OVER)
        return SeriesResult.Accepted(endGame(winner = seat.other, reason = GameEndReason.RESIGNATION))
    }

    fun forfeit(seat: Seat): SeriesResult {
        if (isOver) return SeriesResult.Rejected(MoveError.GAME_OVER)
        return SeriesResult.Accepted(
            copy(status = SeriesStatus.SeriesFinished(winner = seat.other, forfeitedBy = seat)),
        )
    }

    fun nextGame(): Series {
        check(status is SeriesStatus.GameFinished) { "The current game is not finished or the series is over" }
        return copy(
            game = GameState.start(),
            xSeat = xSeat.other,
            status = SeriesStatus.Playing,
            consecutiveTimeouts = emptyMap(),
        )
    }

    fun undo(): Series? {
        if (status !is SeriesStatus.Playing) return null
        val previous = game.undo() ?: return null
        return copy(game = previous)
    }

    fun restartGame(): Series {
        check(status is SeriesStatus.Playing) { "Only a game in progress can be restarted" }
        return copy(game = GameState.start(), consecutiveTimeouts = emptyMap())
    }

    fun rematch(): Series {
        check(isOver) { "A rematch starts only after the series is over" }
        return start(length, firstXSeat = xSeat.other)
    }

    private fun afterMove(next: GameState, timeouts: Map<Seat, Int>): Series =
        when (val gameStatus = next.status) {
            is GameStatus.InProgress -> copy(game = next, consecutiveTimeouts = timeouts)
            is GameStatus.Won -> copy(game = next, consecutiveTimeouts = timeouts)
                .endGame(winner = seatOf(gameStatus.winner), reason = GameEndReason.LINE)
            GameStatus.Draw -> copy(game = next, consecutiveTimeouts = timeouts)
                .endGame(winner = null, reason = GameEndReason.DRAW)
        }

    private fun endGame(winner: Seat?, reason: GameEndReason): Series {
        val record = GameRecord(xSeat = xSeat, winner = winner, reason = reason, moves = game.moves)
        val allRecords = records + record
        return copy(records = allRecords, status = statusAfter(record, allRecords))
    }

    private fun statusAfter(record: GameRecord, allRecords: List<GameRecord>): SeriesStatus {
        val score = SeriesScore.of(allRecords)
        val remaining = length.games - allRecords.size
        val first = score.wins(Seat.FIRST)
        val second = score.wins(Seat.SECOND)
        return when {
            first > second + remaining -> SeriesStatus.SeriesFinished(Seat.FIRST, forfeitedBy = null)
            second > first + remaining -> SeriesStatus.SeriesFinished(Seat.SECOND, forfeitedBy = null)
            remaining == 0 -> SeriesStatus.SeriesFinished(winner = null, forfeitedBy = null)
            else -> SeriesStatus.GameFinished(record)
        }
    }

    private fun copy(
        records: List<GameRecord> = this.records,
        game: GameState = this.game,
        xSeat: Seat = this.xSeat,
        status: SeriesStatus = this.status,
        consecutiveTimeouts: Map<Seat, Int> = this.consecutiveTimeouts,
    ): Series = Series(length, records, game, xSeat, status, consecutiveTimeouts)

    override fun toString(): String =
        "Series(length=$length, game=$gameNumber, xSeat=$xSeat, score=$score, status=$status)"

    companion object {
        const val MAX_TIMEOUTS_IN_A_ROW = 2

        fun start(length: SeriesLength, firstXSeat: Seat): Series = Series(
            length = length,
            records = emptyList(),
            game = GameState.start(),
            xSeat = firstXSeat,
            status = SeriesStatus.Playing,
            consecutiveTimeouts = emptyMap(),
        )
    }
}
