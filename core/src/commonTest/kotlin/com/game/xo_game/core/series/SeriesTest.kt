package com.game.xo_game.core.series

import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.engine.MoveError
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

private val X_WINS = intArrayOf(0, 3, 1, 4, 2)
private val O_WINS = intArrayOf(0, 3, 1, 4, 8, 5)
private val DRAW = intArrayOf(0, 1, 2, 4, 3, 5, 7, 6, 8)

private fun SeriesResult.accepted(): Series = when (this) {
    is SeriesResult.Accepted -> series
    is SeriesResult.Rejected -> fail("Rejected with $error")
}

private fun Series.moves(vararg cells: Int): Series =
    cells.fold(this) { series, cell -> series.play(checkNotNull(series.turnSeat), cell).accepted() }

private fun Series.seatWins(seat: Seat): Series = moves(*if (markOf(seat) == Mark.X) X_WINS else O_WINS)

class SeriesTest {

    @Test
    fun startsWithTheChosenSeatHoldingX() {
        Seat.entries.forEach { seat ->
            val series = Series.start(SeriesLength.BEST_OF_THREE, firstXSeat = seat)
            assertEquals(seat, series.xSeat)
            assertEquals(Mark.X, series.markOf(seat))
            assertEquals(Mark.O, series.markOf(seat.other))
            assertEquals(seat, series.seatOf(Mark.X))
            assertEquals(seat, series.turnSeat)
            assertEquals(1, series.gameNumber)
            assertEquals(SeriesScore.ZERO, series.score)
            assertEquals(SeriesStatus.Playing, series.status)
            assertFalse(series.isOver)
        }
    }

    @Test
    fun seatsTakeTurns() {
        val series = Series.start(SeriesLength.SINGLE_GAME, Seat.SECOND).moves(4)
        assertEquals(Seat.FIRST, series.turnSeat)
        assertEquals(Mark.X, series.game.board[4])
    }

    @Test
    fun playingOutOfTurnIsRejected() {
        val series = Series.start(SeriesLength.SINGLE_GAME, Seat.FIRST)
        assertEquals(SeriesResult.Rejected(MoveError.NOT_YOUR_TURN), series.play(Seat.SECOND, 0))
    }

    @Test
    fun engineErrorsPassThrough() {
        val series = Series.start(SeriesLength.SINGLE_GAME, Seat.FIRST).moves(4)
        assertEquals(SeriesResult.Rejected(MoveError.CELL_OCCUPIED), series.play(Seat.SECOND, 4))
        assertEquals(SeriesResult.Rejected(MoveError.CELL_OUT_OF_RANGE), series.play(Seat.SECOND, 9))
    }

    @Test
    fun singleGameWinEndsTheSeries() {
        val series = Series.start(SeriesLength.SINGLE_GAME, Seat.SECOND).seatWins(Seat.SECOND)
        assertEquals(SeriesStatus.SeriesFinished(Seat.SECOND, forfeitedBy = null), series.status)
        assertEquals(SeriesScore(firstWins = 0, secondWins = 1, draws = 0), series.score)
        val record = series.records.single()
        assertEquals(GameEndReason.LINE, record.reason)
        assertEquals(Seat.SECOND, record.xSeat)
        assertEquals(X_WINS.toList(), record.moves.map { it.cell })
        assertNull(series.turnSeat)
        assertTrue(series.isOver)
    }

    @Test
    fun singleGameDrawIsADrawnSeries() {
        val series = Series.start(SeriesLength.SINGLE_GAME, Seat.FIRST).moves(*DRAW)
        assertEquals(SeriesStatus.SeriesFinished(winner = null, forfeitedBy = null), series.status)
        assertEquals(GameEndReason.DRAW, series.records.single().reason)
    }

    @Test
    fun oWinIsCreditedToTheSeatHoldingO() {
        val series = Series.start(SeriesLength.SINGLE_GAME, Seat.FIRST).moves(*O_WINS)
        assertEquals(SeriesStatus.SeriesFinished(Seat.SECOND, forfeitedBy = null), series.status)
    }

    @Test
    fun bestOfThreeWaitsForTheNextGame() {
        val series = Series.start(SeriesLength.BEST_OF_THREE, Seat.FIRST).seatWins(Seat.FIRST)
        val status = assertIs<SeriesStatus.GameFinished>(series.status)
        assertEquals(Seat.FIRST, status.record.winner)
        assertEquals(1, series.gameNumber)
        assertNull(series.turnSeat)
        assertEquals(SeriesResult.Rejected(MoveError.GAME_OVER), series.play(Seat.SECOND, 8))
    }

    @Test
    fun piecesSwapEveryGame() {
        var series = Series.start(SeriesLength.BEST_OF_FIVE, Seat.FIRST)
        val xSeats = mutableListOf<Seat>()
        repeat(5) {
            xSeats += series.xSeat
            assertEquals(series.xSeat, series.turnSeat)
            series = series.moves(*DRAW)
            if (!series.isOver) series = series.nextGame()
        }
        assertEquals(listOf(Seat.FIRST, Seat.SECOND, Seat.FIRST, Seat.SECOND, Seat.FIRST), xSeats)
        assertEquals(xSeats, series.records.map { it.xSeat })
    }

    @Test
    fun nextGameStartsFresh() {
        val series = Series.start(SeriesLength.BEST_OF_THREE, Seat.FIRST).seatWins(Seat.FIRST).nextGame()
        assertEquals(SeriesStatus.Playing, series.status)
        assertEquals(2, series.gameNumber)
        assertTrue(series.game.board.isEmpty)
        assertEquals(Seat.SECOND, series.xSeat)
        assertEquals(Seat.SECOND, series.turnSeat)
    }

    @Test
    fun nextGameIsOnlyAllowedBetweenGames() {
        val playing = Series.start(SeriesLength.BEST_OF_THREE, Seat.FIRST)
        assertFailsWith<IllegalStateException> { playing.nextGame() }
        val over = Series.start(SeriesLength.SINGLE_GAME, Seat.FIRST).seatWins(Seat.FIRST)
        assertFailsWith<IllegalStateException> { over.nextGame() }
    }

    @Test
    fun twoWinsTakeABestOfThree() {
        val series = Series.start(SeriesLength.BEST_OF_THREE, Seat.FIRST)
            .seatWins(Seat.FIRST).nextGame()
            .seatWins(Seat.FIRST)
        assertEquals(SeriesStatus.SeriesFinished(Seat.FIRST, forfeitedBy = null), series.status)
        assertEquals(2, series.records.size)
    }

    @Test
    fun winThenDrawKeepsTheSeriesOpen() {
        val series = Series.start(SeriesLength.BEST_OF_THREE, Seat.FIRST)
            .seatWins(Seat.FIRST).nextGame()
            .moves(*DRAW)
        assertIs<SeriesStatus.GameFinished>(series.status)
        assertEquals(SeriesScore(1, 0, 1), series.score)
    }

    @Test
    fun winDrawDrawTakesTheSeries() {
        val series = Series.start(SeriesLength.BEST_OF_THREE, Seat.FIRST)
            .seatWins(Seat.SECOND).nextGame()
            .moves(*DRAW).nextGame()
            .moves(*DRAW)
        assertEquals(SeriesStatus.SeriesFinished(Seat.SECOND, forfeitedBy = null), series.status)
        assertEquals(SeriesScore(0, 1, 2), series.score)
    }

    @Test
    fun equalWinsAfterAllGamesIsADraw() {
        val series = Series.start(SeriesLength.BEST_OF_THREE, Seat.FIRST)
            .seatWins(Seat.FIRST).nextGame()
            .seatWins(Seat.SECOND).nextGame()
            .moves(*DRAW)
        assertEquals(SeriesStatus.SeriesFinished(winner = null, forfeitedBy = null), series.status)
        assertEquals(SeriesScore(1, 1, 1), series.score)
    }

    @Test
    fun threeDrawsIsADraw() {
        val series = Series.start(SeriesLength.BEST_OF_THREE, Seat.FIRST)
            .moves(*DRAW).nextGame()
            .moves(*DRAW).nextGame()
            .moves(*DRAW)
        assertEquals(SeriesStatus.SeriesFinished(winner = null, forfeitedBy = null), series.status)
    }

    @Test
    fun bestOfFiveEndsEarlyWhenTheLeaderCannotBeCaught() {
        val series = Series.start(SeriesLength.BEST_OF_FIVE, Seat.FIRST)
            .seatWins(Seat.FIRST).nextGame()
            .seatWins(Seat.FIRST).nextGame()
            .moves(*DRAW).nextGame()
            .moves(*DRAW)
        assertEquals(SeriesStatus.SeriesFinished(Seat.FIRST, forfeitedBy = null), series.status)
        assertEquals(4, series.records.size)
    }

    @Test
    fun bestOfFiveGoesOnWhileTheTrailerCanStillTie() {
        val series = Series.start(SeriesLength.BEST_OF_FIVE, Seat.FIRST)
            .seatWins(Seat.FIRST).nextGame()
            .seatWins(Seat.FIRST).nextGame()
            .moves(*DRAW)
        assertIs<SeriesStatus.GameFinished>(series.status)
    }

    @Test
    fun resignLosesOnlyTheCurrentGame() {
        val series = Series.start(SeriesLength.BEST_OF_THREE, Seat.FIRST).moves(4).resign(Seat.SECOND).accepted()
        val status = assertIs<SeriesStatus.GameFinished>(series.status)
        assertEquals(Seat.FIRST, status.record.winner)
        assertEquals(GameEndReason.RESIGNATION, status.record.reason)
        assertEquals(1, status.record.moves.size)
        assertEquals(SeriesStatus.Playing, series.nextGame().status)
    }

    @Test
    fun resignWorksOutOfTurn() {
        val series = Series.start(SeriesLength.SINGLE_GAME, Seat.FIRST).resign(Seat.SECOND).accepted()
        assertEquals(SeriesStatus.SeriesFinished(Seat.FIRST, forfeitedBy = null), series.status)
    }

    @Test
    fun resignCanDecideTheSeries() {
        val series = Series.start(SeriesLength.BEST_OF_THREE, Seat.FIRST)
            .seatWins(Seat.SECOND).nextGame()
            .resign(Seat.FIRST).accepted()
        assertEquals(SeriesStatus.SeriesFinished(Seat.SECOND, forfeitedBy = null), series.status)
    }

    @Test
    fun resignIsRejectedBetweenGamesAndAfterTheEnd() {
        val between = Series.start(SeriesLength.BEST_OF_THREE, Seat.FIRST).seatWins(Seat.FIRST)
        assertEquals(SeriesResult.Rejected(MoveError.GAME_OVER), between.resign(Seat.SECOND))
        val over = Series.start(SeriesLength.SINGLE_GAME, Seat.FIRST).seatWins(Seat.FIRST)
        assertEquals(SeriesResult.Rejected(MoveError.GAME_OVER), over.resign(Seat.SECOND))
    }

    @Test
    fun leavingForfeitsTheWholeSeries() {
        val series = Series.start(SeriesLength.BEST_OF_FIVE, Seat.FIRST)
            .seatWins(Seat.FIRST).nextGame()
            .moves(0)
            .forfeit(Seat.FIRST).accepted()
        assertEquals(SeriesStatus.SeriesFinished(Seat.SECOND, forfeitedBy = Seat.FIRST), series.status)
        assertEquals(1, series.records.size)
        assertTrue(series.isOver)
        assertEquals(SeriesResult.Rejected(MoveError.GAME_OVER), series.play(Seat.SECOND, 4))
    }

    @Test
    fun leavingBetweenGamesForfeits() {
        val series = Series.start(SeriesLength.BEST_OF_THREE, Seat.FIRST).seatWins(Seat.FIRST).forfeit(Seat.FIRST).accepted()
        assertEquals(SeriesStatus.SeriesFinished(Seat.SECOND, forfeitedBy = Seat.FIRST), series.status)
    }

    @Test
    fun cannotForfeitAFinishedSeries() {
        val series = Series.start(SeriesLength.SINGLE_GAME, Seat.FIRST).seatWins(Seat.FIRST)
        assertEquals(SeriesResult.Rejected(MoveError.GAME_OVER), series.forfeit(Seat.SECOND))
    }

    @Test
    fun forfeitStatusMustFavorTheOtherSeat() {
        assertFailsWith<IllegalArgumentException> { SeriesStatus.SeriesFinished(Seat.FIRST, forfeitedBy = Seat.FIRST) }
        assertFailsWith<IllegalArgumentException> { SeriesStatus.SeriesFinished(null, forfeitedBy = Seat.FIRST) }
    }

    @Test
    fun recordsRejectInconsistentResults() {
        assertFailsWith<IllegalArgumentException> { GameRecord(Seat.FIRST, null, GameEndReason.LINE, emptyList()) }
        assertFailsWith<IllegalArgumentException> { GameRecord(Seat.FIRST, Seat.FIRST, GameEndReason.DRAW, emptyList()) }
    }

    @Test
    fun timeoutPlaysARandomMoveForTheSeatOnTurn() {
        val start = Series.start(SeriesLength.SINGLE_GAME, Seat.SECOND)
        val series = start.timeout(Random(7)).accepted()
        val move = assertNotNull(series.game.lastMove)
        assertEquals(Mark.X, move.mark)
        assertTrue(start.game.board.isEmptyAt(move.cell))
        assertEquals(1, series.timeoutsInARow(Seat.SECOND))
        assertEquals(Seat.FIRST, series.turnSeat)
    }

    @Test
    fun twoTimeoutsInARowLoseTheGame() {
        val series = Series.start(SeriesLength.BEST_OF_THREE, Seat.FIRST)
            .timeout(Random(1)).accepted()
            .let { it.play(Seat.SECOND, it.game.board.emptyCells.first()).accepted() }
            .timeout(Random(2)).accepted()
        val status = assertIs<SeriesStatus.GameFinished>(series.status)
        assertEquals(Seat.SECOND, status.record.winner)
        assertEquals(GameEndReason.TIMEOUT, status.record.reason)
        assertEquals(0, series.nextGame().timeoutsInARow(Seat.FIRST))
    }

    @Test
    fun playingYourselfResetsTheTimeoutCount() {
        var series = Series.start(SeriesLength.SINGLE_GAME, Seat.FIRST).timeout(Random(3)).accepted()
        series = series.play(Seat.SECOND, series.game.board.emptyCells.first()).accepted()
        series = series.play(Seat.FIRST, series.game.board.emptyCells.first()).accepted()
        assertEquals(0, series.timeoutsInARow(Seat.FIRST))
        series = series.play(Seat.SECOND, series.game.board.emptyCells.first()).accepted()
        series = series.timeout(Random(4)).accepted()
        assertEquals(1, series.timeoutsInARow(Seat.FIRST))
        assertTrue(series.status is SeriesStatus.Playing || series.records.single().reason != GameEndReason.TIMEOUT)
    }

    @Test
    fun timeoutsAreCountedPerSeat() {
        var series = Series.start(SeriesLength.SINGLE_GAME, Seat.FIRST)
        series = series.timeout(Random(5)).accepted()
        series = series.timeout(Random(6)).accepted()
        assertEquals(1, series.timeoutsInARow(Seat.FIRST))
        assertEquals(1, series.timeoutsInARow(Seat.SECOND))
        assertEquals(SeriesStatus.Playing, series.status)
    }

    @Test
    fun timeoutMoveCanEndTheGame() {
        val almostFull = Series.start(SeriesLength.SINGLE_GAME, Seat.FIRST).moves(0, 1, 2, 4, 3, 5, 7, 6)
        val series = almostFull.timeout(Random(0)).accepted()
        assertEquals(8, series.game.lastMove?.cell)
        assertEquals(GameEndReason.DRAW, series.records.single().reason)
    }

    @Test
    fun timeoutIsRejectedWhenNotPlaying() {
        val over = Series.start(SeriesLength.SINGLE_GAME, Seat.FIRST).seatWins(Seat.FIRST)
        assertEquals(SeriesResult.Rejected(MoveError.GAME_OVER), over.timeout(Random(0)))
    }

    @Test
    fun undoStaysInsideTheCurrentGame() {
        val series = Series.start(SeriesLength.BEST_OF_THREE, Seat.FIRST).moves(4, 0)
        val undone = assertNotNull(series.undo())
        assertEquals(listOf(4), undone.game.moves.map { it.cell })
        assertEquals(Seat.SECOND, undone.turnSeat)
        assertNull(Series.start(SeriesLength.SINGLE_GAME, Seat.FIRST).undo())
        assertNull(Series.start(SeriesLength.BEST_OF_THREE, Seat.FIRST).seatWins(Seat.FIRST).undo())
    }

    @Test
    fun restartClearsOnlyTheCurrentGame() {
        val series = Series.start(SeriesLength.BEST_OF_THREE, Seat.FIRST)
            .seatWins(Seat.FIRST).nextGame()
            .moves(4, 0)
            .restartGame()
        assertTrue(series.game.board.isEmpty)
        assertEquals(Seat.SECOND, series.xSeat)
        assertEquals(1, series.records.size)
        assertEquals(2, series.gameNumber)
        assertFailsWith<IllegalStateException> {
            Series.start(SeriesLength.SINGLE_GAME, Seat.FIRST).seatWins(Seat.FIRST).restartGame()
        }
    }

    @Test
    fun rematchSwapsPiecesFromTheLastGame() {
        val single = Series.start(SeriesLength.SINGLE_GAME, Seat.FIRST).seatWins(Seat.FIRST).rematch()
        assertEquals(Seat.SECOND, single.xSeat)
        assertEquals(SeriesLength.SINGLE_GAME, single.length)
        assertEquals(SeriesScore.ZERO, single.score)
        assertEquals(SeriesStatus.Playing, single.status)

        val bestOfThree = Series.start(SeriesLength.BEST_OF_THREE, Seat.FIRST)
            .seatWins(Seat.FIRST).nextGame()
            .seatWins(Seat.SECOND).nextGame()
            .moves(*DRAW)
        assertEquals(Seat.FIRST, bestOfThree.xSeat)
        assertEquals(Seat.SECOND, bestOfThree.rematch().xSeat)

        assertFailsWith<IllegalStateException> { Series.start(SeriesLength.SINGLE_GAME, Seat.FIRST).rematch() }
    }

    @Test
    fun randomSeriesAlwaysStayConsistent() {
        val random = Random(2026)
        repeat(300) {
            val length = SeriesLength.entries.random(random)
            var series = Series.start(length, Seat.entries.random(random))
            var steps = 0
            while (!series.isOver) {
                check(++steps < 200) { "Series did not finish: $series" }
                series = when (series.status) {
                    is SeriesStatus.GameFinished -> series.nextGame()
                    SeriesStatus.Playing -> {
                        val seat = checkNotNull(series.turnSeat)
                        when (random.nextInt(20)) {
                            0 -> series.resign(Seat.entries.random(random)).accepted()
                            1 -> series.timeout(random).accepted()
                            2 -> series.forfeit(Seat.entries.random(random)).accepted()
                            else -> series.play(seat, series.game.board.emptyCells.random(random)).accepted()
                        }
                    }
                    is SeriesStatus.SeriesFinished -> error("unreachable")
                }
                assertTrue(series.records.size <= length.games)
                assertEquals(series.records.size, series.score.gamesPlayed)
            }
            val finished = assertIs<SeriesStatus.SeriesFinished>(series.status)
            if (finished.forfeitedBy == null) {
                val score = series.score
                val remaining = length.games - series.records.size
                val decidedEarly = finished.winner != null &&
                    score.wins(finished.winner) > score.wins(finished.winner.other) + remaining
                assertTrue(remaining == 0 || decidedEarly, "ended without being decided: $series")
                if (finished.winner == null) assertEquals(score.firstWins, score.secondWins)
            }
        }
    }
}
