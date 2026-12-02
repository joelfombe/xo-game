package com.game.xo_game.core.protocol

import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.engine.MoveError
import com.game.xo_game.core.engine.WinLine
import com.game.xo_game.core.series.GameEndReason
import com.game.xo_game.core.series.Seat
import com.game.xo_game.core.series.Series
import com.game.xo_game.core.series.SeriesLength
import com.game.xo_game.core.series.SeriesResult
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.fail

private fun Series.moves(vararg cells: Int): Series = cells.fold(this) { series, cell ->
    when (val result = series.play(checkNotNull(series.turnSeat), cell)) {
        is SeriesResult.Accepted -> result.series
        is SeriesResult.Rejected -> fail("Rejected with ${result.error}")
    }
}

class SnapshotsTest {

    @Test
    fun aGameInProgressShowsTheBoardTurnAndDeadline() {
        val series = Series.start(SeriesLength.BEST_OF_THREE, firstXSeat = Seat.SECOND).moves(4)
        val snapshot = series.snapshot(deadline = 15_000, serverTime = 1_000)

        assertEquals(Mark.X, snapshot.board[4])
        assertEquals(Seat.SECOND, snapshot.xSeat)
        assertEquals(Seat.FIRST, snapshot.turn)
        assertEquals(1, snapshot.gameNumber)
        assertEquals(listOf(4), snapshot.moves)
        assertNull(snapshot.lastGame)
        assertEquals(15_000, snapshot.deadline)
        assertEquals(1_000, snapshot.serverTime)
    }

    @Test
    fun aFinishedGameCarriesItsWinnerAndLine() {
        val series = Series.start(SeriesLength.BEST_OF_THREE, firstXSeat = Seat.FIRST).moves(0, 3, 1, 4, 2)
        val snapshot = series.snapshot(deadline = null, serverTime = 0)

        assertNull(snapshot.turn)
        assertEquals(Score(1, 0, 0), snapshot.score)
        assertEquals(GameSummary(Seat.FIRST, GameEndReason.LINE, listOf(WinLine.TOP_ROW)), snapshot.lastGame)
    }

    @Test
    fun aResignationHasNoWinLine() {
        val series = Series.start(SeriesLength.SINGLE_GAME, firstXSeat = Seat.FIRST).moves(0)
        val resigned = (series.resign(Seat.SECOND) as SeriesResult.Accepted).series

        assertEquals(GameSummary(Seat.FIRST, GameEndReason.RESIGNATION, emptyList()), resigned.snapshot(null, 0).lastGame)
    }

    @Test
    fun theTurnTimeoutsCountTheFirstTimeout() {
        val series = Series.start(SeriesLength.SINGLE_GAME, firstXSeat = Seat.FIRST).moves(0)
        val afterTimeout = (series.timeout(Random(3)) as SeriesResult.Accepted).series

        assertEquals(0, afterTimeout.snapshot(null, 0).turnTimeouts)
        val second = (afterTimeout.timeout(Random(3)) as SeriesResult.Accepted).series
        assertEquals(1, second.snapshot(null, 0).turnTimeouts)
    }

    @Test
    fun moveErrorsMapToProtocolCodes() {
        MoveError.entries.forEach { error -> assertEquals(error.name, error.toErrorCode().name) }
    }
}
