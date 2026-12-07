package com.game.xo_game.core.protocol

import com.game.xo_game.core.engine.GameStatus
import com.game.xo_game.core.engine.MoveError
import com.game.xo_game.core.series.GameRecord
import com.game.xo_game.core.series.Series
import com.game.xo_game.core.series.SeriesScore
import com.game.xo_game.core.series.SeriesStatus

fun SeriesScore.toScore(): Score = Score(firstWins, secondWins, draws)

fun Series.snapshot(deadline: Long?, serverTime: Long): MatchSnapshot {
    val record = when (val status = status) {
        is SeriesStatus.GameFinished -> status.record
        is SeriesStatus.SeriesFinished -> records.lastOrNull()
        SeriesStatus.Playing -> null
    }
    return MatchSnapshot(
        board = game.board.toList(),
        xSeat = xSeat,
        turn = turnSeat,
        gameNumber = gameNumber,
        score = score.toScore(),
        moves = game.moves.map { it.cell },
        lastGame = record?.let { summaryOf(it) },
        turnTimeouts = turnSeat?.let(::timeoutsInARow) ?: 0,
        deadline = deadline,
        serverTime = serverTime,
    )
}

private fun Series.summaryOf(record: GameRecord): GameSummary = GameSummary(
    winner = record.winner,
    reason = record.reason,
    winLines = (game.status as? GameStatus.Won)?.lines.orEmpty(),
)

fun MoveError.toErrorCode(): ErrorCode = when (this) {
    MoveError.CELL_OUT_OF_RANGE -> ErrorCode.CELL_OUT_OF_RANGE
    MoveError.CELL_OCCUPIED -> ErrorCode.CELL_OCCUPIED
    MoveError.GAME_OVER -> ErrorCode.GAME_OVER
    MoveError.NOT_YOUR_TURN -> ErrorCode.NOT_YOUR_TURN
}
