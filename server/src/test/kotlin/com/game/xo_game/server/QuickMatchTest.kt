package com.game.xo_game.server

import com.game.xo_game.core.protocol.ClientMessage
import com.game.xo_game.core.protocol.ErrorCode
import com.game.xo_game.core.protocol.MatchMode
import com.game.xo_game.core.protocol.RoomSettings
import com.game.xo_game.core.protocol.ServerMessage
import com.game.xo_game.core.series.MoveTimeLimit
import com.game.xo_game.core.series.SeriesLength
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class QuickMatchTest {

    private fun TestScope.advance(duration: Duration) {
        advanceTimeBy(duration)
        runCurrent()
    }

    @Test
    fun aLonePlayerWaitsInTheQueue() = runTest {
        val harness = ServerHarness(this)
        val fox = harness.connect("Fox")
        fox.send(ClientMessage.QuickMatch)
        fox.send(ClientMessage.QuickMatch)
        fox.expectNothing()
    }

    @Test
    fun twoPlayersInTheQueueStartASingleGame() = runTest {
        val harness = ServerHarness(this)
        val fox = harness.connect("Fox")
        val owl = harness.connect("Owl")
        fox.send(ClientMessage.QuickMatch)
        owl.send(ClientMessage.QuickMatch)

        val foxInfo = fox.expect<ServerMessage.MatchStarted>().match
        val owlInfo = owl.expect<ServerMessage.MatchStarted>().match
        assertEquals(MatchMode.QUICK_MATCH, foxInfo.mode)
        assertEquals(SeriesLength.SINGLE_GAME, foxInfo.length)
        assertEquals(MoveTimeLimit.ONLINE_DEFAULT, foxInfo.timeLimit)
        assertEquals(foxInfo.matchId, owlInfo.matchId)
        assertEquals(setOf(fox.info, owl.info), setOf(foxInfo.first, foxInfo.second))
    }

    @Test
    fun theClockStartsAfterTheIntro() = runTest {
        val harness = ServerHarness(this)
        val fox = harness.connect("Fox")
        val owl = harness.connect("Owl")
        fox.send(ClientMessage.QuickMatch)
        owl.send(ClientMessage.QuickMatch)
        fox.expect<ServerMessage.MatchStarted>()
        assertNull(fox.expect<ServerMessage.MatchState>().state.deadline)

        fox.send(ClientMessage.Move(4))
        fox.expect(ServerMessage.Error(ErrorCode.NOT_YOUR_TURN))

        advance(3.seconds)
        val state = fox.expect<ServerMessage.MatchState>().state
        assertEquals(harness.now + 15_000, state.deadline)
    }

    @Test
    fun cancellingLeavesTheQueue() = runTest {
        val harness = ServerHarness(this)
        val fox = harness.connect("Fox")
        val owl = harness.connect("Owl")
        fox.send(ClientMessage.QuickMatch)
        fox.send(ClientMessage.CancelQueue)
        owl.send(ClientMessage.QuickMatch)
        fox.expectNothing()
        owl.expectNothing()
    }

    @Test
    fun disconnectingLeavesTheQueue() = runTest {
        val harness = ServerHarness(this)
        val fox = harness.connect("Fox")
        val owl = harness.connect("Owl")
        fox.send(ClientMessage.QuickMatch)
        fox.disconnect()
        owl.send(ClientMessage.QuickMatch)
        owl.expectNothing()
    }

    @Test
    fun playersInARoomCannotQueue() = runTest {
        val harness = ServerHarness(this)
        val fox = harness.connect("Fox")
        fox.send(ClientMessage.CreateRoom(RoomSettings()))
        fox.drain()
        fox.send(ClientMessage.QuickMatch)
        fox.expect(ServerMessage.Error(ErrorCode.ALREADY_PLAYING))
    }

    @Test
    fun aQuickMatchEndsWithTheFirstGame() = runTest {
        val harness = ServerHarness(this)
        val fox = harness.connect("Fox")
        val owl = harness.connect("Owl")
        fox.send(ClientMessage.QuickMatch)
        owl.send(ClientMessage.QuickMatch)
        fox.drain()
        owl.drain()
        advance(3.seconds)
        fox.drain()
        owl.drain()

        fox.send(ClientMessage.Resign)
        val messages = fox.drain()
        assertNotNull(messages.filterIsInstance<ServerMessage.MatchEnded>().singleOrNull())
        fox.send(ClientMessage.QuickMatch)
        fox.expectNothing()
    }
}
