package com.game.xo_game.core.series

import com.game.xo_game.core.engine.Move
import com.game.xo_game.core.engine.MoveError

enum class Seat {
    FIRST,
    SECOND;

    val other: Seat
        get() = when (this) {
            FIRST -> SECOND
            SECOND -> FIRST
        }
}

enum class SeriesLength(val games: Int) {
    SINGLE_GAME(1),
    BEST_OF_THREE(3),
    BEST_OF_FIVE(5),
}

enum class GameEndReason {
    LINE,
    DRAW,
    RESIGNATION,
    TIMEOUT,
}

data class GameRecord(
    val xSeat: Seat,
    val winner: Seat?,
    val reason: GameEndReason,
    val moves: List<Move>,
) {
    init {
        require((reason == GameEndReason.DRAW) == (winner == null)) {
            "Only a draw has no winner (reason=$reason, winner=$winner)"
        }
    }
}

data class SeriesScore(val firstWins: Int, val secondWins: Int, val draws: Int) {
    fun wins(seat: Seat): Int = when (seat) {
        Seat.FIRST -> firstWins
        Seat.SECOND -> secondWins
    }

    val gamesPlayed: Int
        get() = firstWins + secondWins + draws

    companion object {
        val ZERO = SeriesScore(0, 0, 0)

        fun of(records: List<GameRecord>): SeriesScore = SeriesScore(
            firstWins = records.count { it.winner == Seat.FIRST },
            secondWins = records.count { it.winner == Seat.SECOND },
            draws = records.count { it.winner == null },
        )
    }
}

sealed interface SeriesStatus {

    data object Playing : SeriesStatus

    data class GameFinished(val record: GameRecord) : SeriesStatus

    data class SeriesFinished(val winner: Seat?, val forfeitedBy: Seat?) : SeriesStatus {
        init {
            require(forfeitedBy == null || winner == forfeitedBy.other) {
                "A forfeit hands the series to the other seat"
            }
        }
    }
}

sealed interface SeriesResult {

    data class Accepted(val series: Series) : SeriesResult

    data class Rejected(val error: MoveError) : SeriesResult
}

fun SeriesResult.seriesOrNull(): Series? = (this as? SeriesResult.Accepted)?.series
