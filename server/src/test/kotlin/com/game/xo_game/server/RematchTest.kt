package com.game.xo_game.server

import com.game.xo_game.core.protocol.ClientMessage
import com.game.xo_game.core.protocol.ErrorCode
import com.game.xo_game.core.protocol.HostMark
import com.game.xo_game.core.protocol.MatchMode
import com.game.xo_game.core.protocol.RoomSettings
import com.game.xo_game.core.protocol.ServerMessage
import com.game.xo_game.core.series.Seat
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class RematchTest {

    private class Pair(val harness: ServerHarness, val host: TestClient, val guest: TestClient)

    private suspend fun TestScope.finished(): Pair {
        val harness = ServerHarness(this)
        val host = harness.connect("Fox")
        val guest = harness.connect("Owl")
        host.send(ClientMessage.CreateRoom(RoomSettings(hostMark = HostMark.X)))
        val code = host.expect<ServerMessage.RoomState>().room.code
        guest.send(ClientMessage.JoinRoom(code))
        host.send(ClientMessage.StartMatch)
        host.send(ClientMessage.Resign)
        host.drain()
        guest.drain()
        return Pair(harness, host, guest)
    }

    @Test
    fun anOfferReachesTheOpponent() = runTest {
        val pair = finished()
        pair.host.send(ClientMessage.Rematch(accept = true))
        val offer = pair.guest.expect<ServerMessage.RematchOffer>()
        assertEquals(pair.host.info, offer.from)
        assertEquals(pair.harness.now + 15_000, offer.deadline)
        pair.host.expectNothing()
    }

    @Test
    fun acceptingStartsANewMatchWithSwappedMarks() = runTest {
        val pair = finished()
        pair.host.send(ClientMessage.Rematch(accept = true))
        pair.guest.send(ClientMessage.Rematch(accept = true))
        val info = pair.host.expect<ServerMessage.MatchStarted>().match
        assertEquals(MatchMode.ROOM, info.mode)
        assertEquals(Seat.SECOND, pair.host.expect<ServerMessage.MatchState>().state.xSeat)
    }

    @Test
    fun decliningTellsTheOtherPlayer() = runTest {
        val pair = finished()
        pair.host.send(ClientMessage.Rematch(accept = true))
        pair.guest.drain()
        pair.guest.send(ClientMessage.Rematch(accept = false))
        pair.host.expect(ServerMessage.RematchDeclined)
        pair.host.send(ClientMessage.Rematch(accept = true))
        pair.host.expect(ServerMessage.Error(ErrorCode.NOT_PLAYING))
    }

    @Test
    fun anUnansweredOfferExpires() = runTest {
        val pair = finished()
        pair.host.send(ClientMessage.Rematch(accept = true))
        pair.guest.drain()
        advanceTimeBy(15.seconds)
        runCurrent()
        pair.host.expect(ServerMessage.RematchDeclined)
    }

    @Test
    fun leavingCancelsTheRematch() = runTest {
        val pair = finished()
        pair.guest.disconnect()
        pair.host.expect(ServerMessage.RematchDeclined)
        pair.host.send(ClientMessage.Rematch(accept = true))
        pair.host.expect(ServerMessage.Error(ErrorCode.NOT_PLAYING))
    }

    @Test
    fun aForfeitedMatchHasNoRematch() = runTest {
        val harness = ServerHarness(this)
        val fox = harness.connect("Fox")
        val owl = harness.connect("Owl")
        fox.send(ClientMessage.QuickMatch)
        owl.send(ClientMessage.QuickMatch)
        fox.send(ClientMessage.Leave)
        fox.drain()
        owl.drain()
        owl.send(ClientMessage.Rematch(accept = true))
        owl.expect(ServerMessage.Error(ErrorCode.NOT_PLAYING))
    }
}
