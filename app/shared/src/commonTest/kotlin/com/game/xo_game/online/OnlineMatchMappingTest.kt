package com.game.xo_game.online

import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.engine.WinLine
import com.game.xo_game.core.protocol.GameSummary
import com.game.xo_game.core.protocol.MatchEndReason
import com.game.xo_game.core.protocol.MatchInfo
import com.game.xo_game.core.protocol.MatchMode
import com.game.xo_game.core.protocol.MatchSnapshot
import com.game.xo_game.core.protocol.Platform
import com.game.xo_game.core.protocol.PlayerInfo
import com.game.xo_game.core.protocol.Score
import com.game.xo_game.core.series.GameEndReason
import com.game.xo_game.core.series.MoveTimeLimit
import com.game.xo_game.core.series.Seat
import com.game.xo_game.core.series.SeriesLength
import com.game.xo_game.feedback.GameCue
import com.game.xo_game.match.ConnectionNotice
import com.game.xo_game.match.Outcome
import com.game.xo_game.match.ResultReason
import com.game.xo_game.match.Tally
import com.game.xo_game.match.Turn
import com.game.xo_game.network.ConnectionStatus
import com.game.xo_game.network.OnlineState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import com.game.xo_game.core.protocol.MatchResult as WireResult

class OnlineMatchMappingTest {

    private val host = PlayerInfo("h", "Fox#1111", 0, Platform.WEB)
    private val guest = PlayerInfo("g", "Owl#2222", 3, Platform.ANDROID)
    private val match = MatchInfo("m", MatchMode.ROOM, Seat.SECOND, host, guest, SeriesLength.BEST_OF_THREE, MoveTimeLimit.FIFTEEN_SECONDS)

    private fun snapshot(
        moves: List<Int> = emptyList(),
        turn: Seat? = Seat.FIRST,
        lastGame: GameSummary? = null,
        score: Score = Score(0, 0, 0),
        gameNumber: Int = 1,
    ) = MatchSnapshot(
        board = List(9) { cell -> moves.indexOf(cell).takeIf { it >= 0 }?.let { if (it % 2 == 0) Mark.X else Mark.O } },
        xSeat = Seat.FIRST,
        turn = turn,
        gameNumber = gameNumber,
        score = score,
        moves = moves,
        lastGame = lastGame,
        turnTimeouts = 0,
        deadline = null,
        serverTime = 0,
    )

    private fun online(
        snapshot: MatchSnapshot? = snapshot(),
        turnEndsAt: Long? = null,
        result: WireResult? = null,
        connection: ConnectionStatus = ConnectionStatus.CONNECTED,
        awayUntil: Long? = null,
    ) = OnlineState(
        connection = connection,
        match = match,
        snapshot = snapshot,
        turnEndsAt = turnEndsAt,
        result = result,
        opponentAwayUntil = awayUntil,
    )

    @Test
    fun noMatchMeansNoScreen() {
        assertNull(onlineMatchUiState(OnlineState(), now = 0))
    }

    @Test
    fun playersAreShownFromYourSeat() {
        val state = onlineMatchUiState(online(), now = 0)!!
        assertEquals("Owl#2222", state.you.name)
        assertEquals("Guest · Android", state.you.detail)
        assertEquals(Mark.O, state.you.mark)
        assertEquals("Fox", state.opponentShortName)
        assertEquals(Mark.X, state.opponent.mark)
        assertEquals(Turn.OPPONENT, state.turn)
        assertEquals("Game 1 of 3 · 15 s per move", state.subtitle)
        assertFalse(state.canRematch)
    }

    @Test
    fun movesKeepTheirOrderAndOwner() {
        val state = onlineMatchUiState(online(snapshot(moves = listOf(4, 0), turn = Seat.FIRST)), now = 0)!!
        assertEquals(listOf(4, 0), state.moves.map { it.cell })
        assertEquals(listOf(false, true), state.moves.map { it.byYou })
        assertEquals(Mark.O, state.cells[0])
    }

    @Test
    fun theCountdownUsesTheLocalDeadline() {
        val state = onlineMatchUiState(online(snapshot(turn = Seat.SECOND), turnEndsAt = 10_000), now = 4_100)!!
        assertEquals(Turn.YOU, state.turn)
        assertEquals(6, state.secondsLeft)
        assertEquals(15, state.totalSeconds)
    }

    @Test
    fun aFinishedGameShowsANoteAndTheLine() {
        val won = GameSummary(Seat.SECOND, GameEndReason.LINE, listOf(WinLine.LEFT_COLUMN))
        val state = onlineMatchUiState(online(snapshot(turn = null, lastGame = won, score = Score(0, 1, 0))), now = 0)!!
        assertEquals("You won game 1", state.gameNote)
        assertEquals(Outcome.WIN, state.gameOutcome)
        assertEquals(setOf(0, 3, 6), state.winningCells)
        assertEquals(Tally(1, 0, 0), state.tally)
        assertFalse(state.canResign)
        assertNull(state.result)
    }

    @Test
    fun theMatchResultExplainsHowItEnded() {
        val lost = GameSummary(Seat.FIRST, GameEndReason.TIMEOUT, emptyList())
        val decided = online(snapshot(turn = null, lastGame = lost), result = WireResult(Seat.FIRST, MatchEndReason.DECIDED, Score(2, 0, 0)))
        assertEquals(ResultReason.Timeout, onlineMatchUiState(decided, now = 0)!!.result?.reason)
        assertEquals(Outcome.LOSS, onlineMatchUiState(decided, now = 0)!!.result?.outcome)

        val left = online(result = WireResult(Seat.SECOND, MatchEndReason.FORFEIT, Score(0, 0, 0)))
        assertEquals(ResultReason.Left, onlineMatchUiState(left, now = 0)!!.result?.reason)
        val gone = online(result = WireResult(Seat.SECOND, MatchEndReason.DISCONNECTED, Score(0, 0, 0)))
        assertEquals(ResultReason.Disconnected, onlineMatchUiState(gone, now = 0)!!.result?.reason)
    }

    @Test
    fun connectionProblemsShowANotice() {
        val away = onlineMatchUiState(online(awayUntil = 25_000), now = 1_000)!!
        assertEquals(ConnectionNotice("Fox", 24, 30), away.connectionNotice)

        val reconnecting = onlineMatchUiState(online(connection = ConnectionStatus.RECONNECTING), now = 0)!!
        assertEquals(ConnectionNotice(null, null, 30), reconnecting.connectionNotice)
    }

    @Test
    fun cuesFollowMovesTheEndAndTheClock() {
        val before = onlineMatchUiState(online(snapshot(turn = Seat.FIRST)), now = 0)!!
        val after = onlineMatchUiState(online(snapshot(moves = listOf(4), turn = Seat.SECOND)), now = 0)!!
        assertEquals(listOf<GameCue>(GameCue.Move(Mark.X, byYou = false)), cuesBetween(before, after))

        val six = onlineMatchUiState(online(snapshot(moves = listOf(4), turn = Seat.SECOND), turnEndsAt = 6_000), now = 0)!!
        val five = onlineMatchUiState(online(snapshot(moves = listOf(4), turn = Seat.SECOND), turnEndsAt = 6_000), now = 1_000)!!
        val four = onlineMatchUiState(online(snapshot(moves = listOf(4), turn = Seat.SECOND), turnEndsAt = 6_000), now = 2_000)!!
        assertEquals(listOf<GameCue>(GameCue.LowTime), cuesBetween(six, five))
        assertEquals(listOf<GameCue>(GameCue.Tick), cuesBetween(five, four))

        val lost = GameSummary(Seat.FIRST, GameEndReason.RESIGNATION, emptyList())
        val ended = onlineMatchUiState(online(snapshot(moves = listOf(4), turn = null, lastGame = lost)), now = 0)!!
        assertTrue(GameCue.GameOver(Outcome.LOSS) in cuesBetween(after, ended))
        val final = onlineMatchUiState(
            online(snapshot(moves = listOf(4), turn = null, lastGame = lost), result = WireResult(Seat.FIRST, MatchEndReason.DECIDED, Score(1, 0, 0))),
            now = 0,
        )!!
        assertEquals(emptyList(), cuesBetween(ended, final))
    }
}
