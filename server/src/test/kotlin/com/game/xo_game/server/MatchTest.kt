package com.game.xo_game.server

import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.protocol.ClientMessage
import com.game.xo_game.core.protocol.ErrorCode
import com.game.xo_game.core.protocol.HostMark
import com.game.xo_game.core.protocol.MatchEndReason
import com.game.xo_game.core.protocol.MatchMode
import com.game.xo_game.core.protocol.MatchResult
import com.game.xo_game.core.protocol.MatchSnapshot
import com.game.xo_game.core.protocol.RoomSettings
import com.game.xo_game.core.protocol.Score
import com.game.xo_game.core.protocol.ServerMessage
import com.game.xo_game.core.series.GameEndReason
import com.game.xo_game.core.series.MoveTimeLimit
import com.game.xo_game.core.series.Seat
import com.game.xo_game.core.series.SeriesLength
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class MatchTest {

    private class Table(val harness: ServerHarness, val host: TestClient, val guest: TestClient)

    private suspend fun TestScope.table(settings: RoomSettings = bestOfThree): Table {
        val harness = ServerHarness(this)
        val host = harness.connect("Fox")
        val guest = harness.connect("Owl")
        host.send(ClientMessage.CreateRoom(settings))
        val code = host.expect<ServerMessage.RoomState>().room.code
        guest.send(ClientMessage.JoinRoom(code))
        host.drain()
        guest.drain()
        return Table(harness, host, guest)
    }

    private suspend fun TestScope.started(settings: RoomSettings = bestOfThree): Table = table(settings).also {
        it.host.send(ClientMessage.StartMatch)
        it.host.drain()
        it.guest.drain()
    }

    private fun TestScope.advance(duration: Duration) {
        advanceTimeBy(duration)
        runCurrent()
    }

    private fun TestClient.state(): MatchSnapshot = expect<ServerMessage.MatchState>().state

    private suspend fun Table.play(vararg moves: Pair<TestClient, Int>) = moves.forEach { (client, cell) ->
        client.send(ClientMessage.Move(cell))
        host.drain()
        guest.drain()
    }

    @Test
    fun onlyTheHostStartsAndOnlyWithAGuest() = runTest {
        val harness = ServerHarness(this)
        val host = harness.connect("Fox")
        host.send(ClientMessage.StartMatch)
        host.expect(ServerMessage.Error(ErrorCode.NOT_PLAYING))
        host.send(ClientMessage.CreateRoom(bestOfThree))
        val code = host.expect<ServerMessage.RoomState>().room.code
        host.send(ClientMessage.StartMatch)
        host.expect(ServerMessage.Error(ErrorCode.ROOM_NOT_READY))

        val guest = harness.connect("Owl")
        guest.send(ClientMessage.JoinRoom(code))
        guest.drain()
        guest.send(ClientMessage.StartMatch)
        guest.expect(ServerMessage.Error(ErrorCode.NOT_HOST))
    }

    @Test
    fun startingSendsTheMatchAndTheFirstState() = runTest {
        val table = table()
        table.host.send(ClientMessage.StartMatch)

        val forHost = table.host.expect<ServerMessage.MatchStarted>().match
        val forGuest = table.guest.expect<ServerMessage.MatchStarted>().match
        assertEquals(Seat.FIRST, forHost.you)
        assertEquals(Seat.SECOND, forGuest.you)
        assertEquals(forHost.copy(you = Seat.SECOND), forGuest)
        assertEquals(MatchMode.ROOM, forHost.mode)
        assertEquals(table.host.info, forHost.first)
        assertEquals(table.guest.info, forHost.second)

        val state = table.host.state()
        assertEquals(state, table.guest.state())
        assertEquals(Seat.FIRST, state.xSeat)
        assertEquals(Seat.FIRST, state.turn)
        assertEquals(table.harness.now + 10_000, state.deadline)
    }

    @Test
    fun theHostCanPlayO() = runTest {
        val table = table(bestOfThree.copy(hostMark = HostMark.O))
        table.host.send(ClientMessage.StartMatch)
        table.host.expect<ServerMessage.MatchStarted>()
        assertEquals(Seat.SECOND, table.host.state().xSeat)
    }

    @Test
    fun movesAreValidatedAndShared() = runTest {
        val table = started()
        table.guest.send(ClientMessage.Move(4))
        table.guest.expect(ServerMessage.Error(ErrorCode.NOT_YOUR_TURN))

        table.host.send(ClientMessage.Move(4))
        val state = table.host.state()
        assertEquals(state, table.guest.state())
        assertEquals(Mark.X, state.board[4])
        assertEquals(Seat.SECOND, state.turn)

        table.guest.send(ClientMessage.Move(4))
        table.guest.expect(ServerMessage.Error(ErrorCode.CELL_OCCUPIED))
        table.guest.send(ClientMessage.Move(9))
        table.guest.expect(ServerMessage.Error(ErrorCode.CELL_OUT_OF_RANGE))
    }

    @Test
    fun aFinishedGameIsFollowedByTheNextWithMarksSwapped() = runTest {
        val table = started()
        table.play(table.host to 0, table.guest to 3, table.host to 1, table.guest to 4)
        table.host.send(ClientMessage.Move(2))

        val finished = table.host.state()
        assertEquals(Seat.FIRST, finished.lastGame?.winner)
        assertEquals(GameEndReason.LINE, finished.lastGame?.reason)
        assertNull(finished.turn)
        assertNull(finished.deadline)

        advance(1799.milliseconds)
        table.host.expectNothing()
        advance(1.milliseconds)
        val next = table.host.state()
        assertEquals(2, next.gameNumber)
        assertEquals(Seat.SECOND, next.xSeat)
        assertEquals(Seat.SECOND, next.turn)
        assertEquals(table.harness.now + 10_000, next.deadline)
    }

    @Test
    fun aDecidedSeriesEndsTheMatchAndFreesThePlayers() = runTest {
        val table = started(bestOfThree.copy(length = SeriesLength.SINGLE_GAME))
        table.play(table.host to 0, table.guest to 3, table.host to 1, table.guest to 4)
        table.host.send(ClientMessage.Move(2))

        table.host.state()
        val ended = ServerMessage.MatchEnded(MatchResult(Seat.FIRST, MatchEndReason.DECIDED, Score(1, 0, 0)))
        table.host.expect(ended)
        table.guest.state()
        table.guest.expect(ended)

        advance(5.seconds)
        table.host.expectNothing()
        table.guest.send(ClientMessage.CreateRoom(bestOfThree))
        table.guest.expect<ServerMessage.RoomState>()
    }

    @Test
    fun aTimeoutPlaysARandomMoveAndTwoInARowLoseTheGame() = runTest {
        val table = started()
        advance(10.seconds)
        val afterTimeout = table.host.state()
        assertEquals(1, afterTimeout.board.count { it == Mark.X })
        assertEquals(Seat.SECOND, afterTimeout.turn)

        val free = afterTimeout.board.indexOfFirst { it == null }
        table.guest.send(ClientMessage.Move(free))
        table.host.drain()
        advance(10.seconds)
        val lost = table.host.state()
        assertEquals(Seat.SECOND, lost.lastGame?.winner)
        assertEquals(GameEndReason.TIMEOUT, lost.lastGame?.reason)
    }

    @Test
    fun withoutATimeLimitThereIsNoDeadline() = runTest {
        val table = table(bestOfThree.copy(timeLimit = MoveTimeLimit.OFF))
        table.host.send(ClientMessage.StartMatch)
        table.host.expect<ServerMessage.MatchStarted>()
        assertNull(table.host.state().deadline)
        advance(5.seconds * 60)
        table.host.expectNothing()
    }

    @Test
    fun resigningLosesOnlyTheCurrentGame() = runTest {
        val table = started()
        table.guest.send(ClientMessage.Resign)
        val state = table.host.state()
        assertEquals(Seat.FIRST, state.lastGame?.winner)
        assertEquals(GameEndReason.RESIGNATION, state.lastGame?.reason)
        assertEquals(Score(1, 0, 0), state.score)
        table.host.expectNothing()
    }

    @Test
    fun leavingForfeitsTheSeries() = runTest {
        val table = started()
        table.host.send(ClientMessage.Leave)
        val ended = ServerMessage.MatchEnded(MatchResult(Seat.SECOND, MatchEndReason.FORFEIT, Score(0, 0, 0)))
        table.guest.expect(ended)
        table.host.expect(ended)
    }

    @Test
    fun aDisconnectionPausesTheClockUntilThePlayerReturns() = runTest {
        val table = started()
        advance(4.seconds)
        table.host.disconnect()
        val notice = table.guest.expect<ServerMessage.OpponentDisconnected>()
        assertEquals(table.harness.now + 30_000, notice.deadline)

        advance(25.seconds)
        table.guest.expectNothing()

        val back = table.harness.connect("Fox", token = table.host.token)
        assertEquals(Seat.FIRST, back.expect<ServerMessage.MatchStarted>().match.you)
        table.guest.expect(ServerMessage.OpponentReconnected)
        val resumed = back.state()
        assertEquals(resumed, table.guest.state())
        assertEquals(table.harness.now + 6_000, resumed.deadline)
    }

    @Test
    fun aPlayerWhoDoesNotReturnLosesTheMatch() = runTest {
        val table = started()
        table.guest.disconnect()
        table.host.expect<ServerMessage.OpponentDisconnected>()

        advance(30.seconds)
        table.host.expect(ServerMessage.MatchEnded(MatchResult(Seat.FIRST, MatchEndReason.DISCONNECTED, Score(0, 0, 0))))
    }

    @Test
    fun aReturningPlayerLearnsTheOpponentIsAway() = runTest {
        val table = started()
        table.host.disconnect()
        table.guest.drain()
        advance(5.seconds)
        table.guest.disconnect()
        advance(5.seconds)

        val back = table.harness.connect("Fox", token = table.host.token)
        back.expect<ServerMessage.MatchStarted>()
        assertEquals(table.harness.now + 25_000, back.expect<ServerMessage.OpponentDisconnected>().deadline)
        assertNull(back.state().deadline)
    }

    private companion object {
        val bestOfThree = RoomSettings(SeriesLength.BEST_OF_THREE, HostMark.X, MoveTimeLimit.TEN_SECONDS)
    }
}
