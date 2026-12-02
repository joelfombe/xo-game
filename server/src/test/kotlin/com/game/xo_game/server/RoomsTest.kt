package com.game.xo_game.server

import com.game.xo_game.core.protocol.ClientMessage
import com.game.xo_game.core.protocol.ErrorCode
import com.game.xo_game.core.protocol.HostMark
import com.game.xo_game.core.protocol.RoomClosedReason
import com.game.xo_game.core.protocol.RoomCode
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
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class RoomsTest {

    private val settings = RoomSettings(SeriesLength.BEST_OF_THREE, HostMark.X, MoveTimeLimit.TEN_SECONDS)

    private suspend fun TestScope.hostWithRoom(harness: ServerHarness): Pair<TestClient, String> {
        val host = harness.connect("Fox")
        host.send(ClientMessage.CreateRoom(settings))
        return host to host.expect<ServerMessage.RoomState>().room.code
    }

    private fun TestScope.advance(duration: kotlin.time.Duration) {
        advanceTimeBy(duration)
        runCurrent()
    }

    @Test
    fun creatingARoomReturnsItsCodeAndExpiry() = runTest {
        val harness = ServerHarness(this)
        val host = harness.connect("Fox")
        host.send(ClientMessage.CreateRoom(settings))
        val room = host.expect<ServerMessage.RoomState>().room

        assertEquals(room.code, RoomCode.normalize(room.code))
        assertEquals(host.info, room.host)
        assertNull(room.guest)
        assertEquals(settings, room.settings)
        assertEquals(harness.now + 10.minutes.inWholeMilliseconds, room.expiresAt)
    }

    @Test
    fun aGuestJoinsWithTheFormattedCode() = runTest {
        val harness = ServerHarness(this)
        val (host, code) = hostWithRoom(harness)
        val guest = harness.connect("Owl")
        guest.send(ClientMessage.JoinRoom(RoomCode.format(code).lowercase()))

        val forGuest = guest.expect<ServerMessage.RoomState>().room
        assertEquals(forGuest, host.expect<ServerMessage.RoomState>().room)
        assertEquals(guest.info, forGuest.guest)
        assertNull(forGuest.expiresAt)
    }

    @Test
    fun unknownOrFullRoomsAreNotFound() = runTest {
        val harness = ServerHarness(this)
        val (_, code) = hostWithRoom(harness)
        val guest = harness.connect("Owl")
        val late = harness.connect("Lion")

        late.send(ClientMessage.JoinRoom("ABCDEF"))
        late.expect(ServerMessage.Error(ErrorCode.ROOM_NOT_FOUND))
        late.send(ClientMessage.JoinRoom("nope"))
        late.expect(ServerMessage.Error(ErrorCode.ROOM_NOT_FOUND))

        guest.send(ClientMessage.JoinRoom(code))
        late.send(ClientMessage.JoinRoom(code))
        late.expect(ServerMessage.Error(ErrorCode.ROOM_NOT_FOUND))
    }

    @Test
    fun aPlayerIsInOneRoomAtATime() = runTest {
        val harness = ServerHarness(this)
        val (host, code) = hostWithRoom(harness)

        host.send(ClientMessage.CreateRoom(settings))
        host.expect(ServerMessage.Error(ErrorCode.ALREADY_PLAYING))
        host.send(ClientMessage.JoinRoom(code))
        host.expect(ServerMessage.Error(ErrorCode.ALREADY_PLAYING))
    }

    @Test
    fun whenTheGuestLeavesTheHostWaitsAgain() = runTest {
        val harness = ServerHarness(this)
        val (host, code) = hostWithRoom(harness)
        val guest = harness.connect("Owl")
        guest.send(ClientMessage.JoinRoom(code))
        host.drain()
        guest.drain()

        advance(1.minutes)
        guest.send(ClientMessage.Leave)
        val room = host.expect<ServerMessage.RoomState>().room
        assertNull(room.guest)
        assertEquals(harness.now + 10.minutes.inWholeMilliseconds, room.expiresAt)
        guest.expectNothing()

        guest.send(ClientMessage.CreateRoom(settings))
        guest.expect<ServerMessage.RoomState>()
    }

    @Test
    fun whenTheHostLeavesTheRoomCloses() = runTest {
        val harness = ServerHarness(this)
        val (host, code) = hostWithRoom(harness)
        val guest = harness.connect("Owl")
        guest.send(ClientMessage.JoinRoom(code))
        host.drain()
        guest.drain()

        host.send(ClientMessage.Leave)
        guest.expect(ServerMessage.RoomClosed(RoomClosedReason.HOST_LEFT))
        host.expectNothing()

        val other = harness.connect("Lion")
        other.send(ClientMessage.JoinRoom(code))
        other.expect(ServerMessage.Error(ErrorCode.ROOM_NOT_FOUND))
    }

    @Test
    fun anEmptyRoomExpiresAfterTenMinutes() = runTest {
        val harness = ServerHarness(this)
        val (host, code) = hostWithRoom(harness)

        advance(10.minutes - 1.seconds)
        host.expectNothing()
        advance(1.seconds)
        host.expect(ServerMessage.RoomClosed(RoomClosedReason.EXPIRED))

        val guest = harness.connect("Owl")
        guest.send(ClientMessage.JoinRoom(code))
        guest.expect(ServerMessage.Error(ErrorCode.ROOM_NOT_FOUND))
    }

    @Test
    fun aFullRoomDoesNotExpire() = runTest {
        val harness = ServerHarness(this)
        val (host, code) = hostWithRoom(harness)
        val guest = harness.connect("Owl")
        guest.send(ClientMessage.JoinRoom(code))
        host.drain()

        advance(20.minutes)
        host.expectNothing()
    }

    @Test
    fun leavingWithoutARoomIsAnError() = runTest {
        val harness = ServerHarness(this)
        val player = harness.connect("Fox")
        player.send(ClientMessage.Leave)
        player.expect(ServerMessage.Error(ErrorCode.NOT_PLAYING))
    }

    @Test
    fun theHostGetsTheRoomBackAfterReconnecting() = runTest {
        val harness = ServerHarness(this)
        val (host, code) = hostWithRoom(harness)
        host.disconnect()
        advance(20.seconds)

        val again = harness.connect("Fox", token = host.token)
        assertEquals(code, again.expect<ServerMessage.RoomState>().room.code)
        advance(1.minutes)
        again.expectNothing()
    }

    @Test
    fun theRoomClosesWhenTheHostDoesNotComeBack() = runTest {
        val harness = ServerHarness(this)
        val (host, code) = hostWithRoom(harness)
        val guest = harness.connect("Owl")
        guest.send(ClientMessage.JoinRoom(code))
        guest.drain()

        host.disconnect()
        advance(29.seconds)
        guest.expectNothing()
        advance(1.seconds)
        guest.expect(ServerMessage.RoomClosed(RoomClosedReason.HOST_LEFT))
    }

    @Test
    fun theGuestSeatFreesWhenTheGuestDoesNotComeBack() = runTest {
        val harness = ServerHarness(this)
        val (host, code) = hostWithRoom(harness)
        val guest = harness.connect("Owl")
        guest.send(ClientMessage.JoinRoom(code))
        host.drain()

        guest.disconnect()
        advance(30.seconds)
        assertNull(host.expect<ServerMessage.RoomState>().room.guest)
    }
}
