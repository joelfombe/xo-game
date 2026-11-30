package com.game.xo_game.ui.local

import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.series.GameEndReason
import com.game.xo_game.core.series.MoveTimeLimit
import com.game.xo_game.core.series.Seat
import com.game.xo_game.core.series.SeriesLength
import com.game.xo_game.local.LocalGameResult
import com.game.xo_game.local.LocalMatchUiState
import com.game.xo_game.local.LocalPlayer
import kotlin.test.Test
import kotlin.test.assertEquals

class LocalTextsTest {

    private fun state(
        length: SeriesLength = SeriesLength.BEST_OF_THREE,
        timeLimit: MoveTimeLimit = MoveTimeLimit.OFF,
        ana: Int = 0,
        bruno: Int = 0,
        turn: Seat? = Seat.FIRST,
        secondsLeft: Int? = null,
        lastGame: LocalGameResult? = null,
        matchOver: Boolean = false,
        matchWinner: Seat? = null,
        gameNumber: Int = 1,
    ) = LocalMatchUiState(
        player1 = LocalPlayer("Ana", 0, Mark.X, ana),
        player2 = LocalPlayer("Bruno", 3, Mark.O, bruno),
        length = length,
        timeLimit = timeLimit,
        tabletop = false,
        gameNumber = gameNumber,
        turn = turn,
        secondsLeft = secondsLeft,
        lastGame = lastGame,
        matchOver = matchOver,
        matchWinner = matchWinner,
    )

    @Test
    fun turnTextNamesThePlayerToMove() {
        assertEquals("Ana's turn", state().turnText())
        assertEquals("Bruno's turn", state(turn = Seat.SECOND).turnText())
    }

    @Test
    fun turnTextShowsTheSecondsLeftWithTwoDigits() {
        assertEquals("Ana's turn · 09 s", state(secondsLeft = 9).turnText())
        assertEquals("Ana's turn · 15 s", state(secondsLeft = 15).turnText())
    }

    @Test
    fun turnTextAnnouncesTheGameResult() {
        val win = LocalGameResult(2, Seat.FIRST, GameEndReason.LINE)
        assertEquals("Ana wins game 2!", state(turn = null, lastGame = win).turnText())
        val draw = LocalGameResult(1, null, GameEndReason.DRAW)
        assertEquals("Game 1 is a draw", state(turn = null, lastGame = draw).turnText())
        assertEquals("It's a draw", state(SeriesLength.SINGLE_GAME, turn = null, lastGame = draw).turnText())
    }

    @Test
    fun statusShowsTurnTimerAndGameOutcome() {
        assertEquals("Your turn — pass the phone after", state().statusOf(Seat.FIRST, compact = true))
        assertEquals("Your turn", state().statusOf(Seat.FIRST, compact = false))
        assertEquals("Waiting", state().statusOf(Seat.SECOND, compact = true))
        val win = LocalGameResult(2, Seat.FIRST, GameEndReason.LINE)
        assertEquals("Won game 2", state(turn = null, lastGame = win).statusOf(Seat.FIRST, compact = true))
        assertEquals("Lost game 2", state(turn = null, lastGame = win).statusOf(Seat.SECOND, compact = true))
    }

    @Test
    fun summariesDescribeLengthTimerAndProgress() {
        assertEquals("Best of 3 · No timer", state().rulesSummary())
        assertEquals("1 game · 10 s per move", state(SeriesLength.SINGLE_GAME, MoveTimeLimit.TEN_SECONDS).rulesSummary())
        assertEquals("Game 2 of 3", state(gameNumber = 2).gameProgress())
        assertEquals("Final", state(matchOver = true).gameProgress())
    }

    @Test
    fun seriesResultsShowTheGameScore() {
        val won = state(ana = 2, matchOver = true, matchWinner = Seat.FIRST, turn = null)
        assertEquals("Ana wins the match!", won.resultTitle())
        assertEquals("Best of 3 · 2 games to 0", won.resultMessage())
        val drawn = state(length = SeriesLength.BEST_OF_FIVE, ana = 1, bruno = 1, matchOver = true, turn = null)
        assertEquals("It's a draw", drawn.resultTitle())
        assertEquals("Best of 5 · 1 game each", drawn.resultMessage())
    }

    @Test
    fun singleGameResultsExplainHowItEnded() {
        val line = state(
            SeriesLength.SINGLE_GAME,
            turn = null,
            lastGame = LocalGameResult(1, Seat.SECOND, GameEndReason.LINE),
            matchOver = true,
            matchWinner = Seat.SECOND,
        )
        assertEquals("Bruno wins!", line.resultTitle())
        assertEquals("Bruno got three in a line.", line.resultMessage())
        val timeout = line.copy(lastGame = LocalGameResult(1, Seat.SECOND, GameEndReason.TIMEOUT))
        assertEquals("Ana ran out of time twice.", timeout.resultMessage())
    }
}
