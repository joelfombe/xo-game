package com.game.xo_game.network

import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.core.protocol.ClientMessage
import com.game.xo_game.core.protocol.ErrorCode
import com.game.xo_game.core.protocol.Platform
import com.game.xo_game.core.protocol.PlayerInfo
import com.game.xo_game.core.protocol.RoomSettings
import com.game.xo_game.core.protocol.RoomView
import com.game.xo_game.core.protocol.ServerMessage
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class OnlineClientTest {

    private val transport = FakeTransport()
    private val store = MemorySessionStore()
    private val profile = PlayerInfo("p1", "Fox#4821", 2, Platform.ANDROID)
    private var urls = listOf("ws://test/ws")

    private fun TestScope.client() = OnlineClient(
        transport = transport,
        sessionStore = store,
        profile = { PlayerProfile("Fox#4821", 2) },
        scope = backgroundScope,
        urls = urls,
        platform = Platform.ANDROID,
        clock = { testScheduler.currentTime },
    )

    @Test
    fun connectingSaysHelloAndKeepsTheToken() = runTest {
        val client = client()
        client.connect()
        runCurrent()
        assertEquals(ConnectionStatus.CONNECTING, client.state.value.connection)
        assertEquals(
            listOf<ClientMessage>(ClientMessage.Hello(null, "Fox#4821", 2, Platform.ANDROID)),
            transport.current.sent,
        )

        transport.current.receive(ServerMessage.Welcome("token-1", profile, serverTime = 0))
        runCurrent()
        assertEquals(ConnectionStatus.CONNECTED, client.state.value.connection)
        assertEquals(profile, client.state.value.profile)
        assertEquals("token-1", store.token)
    }

    @Test
    fun messagesAreSentOnlyWhileConnected() = runTest {
        val client = client()
        assertFalse(client.send(ClientMessage.QuickMatch))
        client.connect()
        runCurrent()
        transport.current.receive(ServerMessage.Welcome("token-1", profile, serverTime = 0))
        runCurrent()

        assertTrue(client.send(ClientMessage.Move(4)))
        runCurrent()
        assertEquals(ClientMessage.Move(4), transport.current.sent.last())
    }

    @Test
    fun searchingJoinsTheQueueOnceConnectedAndAgainAfterReconnecting() = runTest {
        val client = client()
        client.startSearch()
        runCurrent()
        assertEquals(0L, client.state.value.searchingSince)
        transport.current.receive(ServerMessage.Welcome("token-1", profile, serverTime = 0))
        runCurrent()
        assertEquals(ClientMessage.QuickMatch, transport.current.sent.last())

        transport.current.drop()
        advanceTimeBy(1_500)
        runCurrent()
        transport.current.receive(ServerMessage.Welcome("token-1", profile, serverTime = 0))
        runCurrent()
        assertEquals(ClientMessage.QuickMatch, transport.current.sent.last())

        client.cancelSearch()
        runCurrent()
        assertEquals(ClientMessage.CancelQueue, transport.current.sent.last())
        assertEquals(null, client.state.value.searchingSince)
    }

    @Test
    fun aDroppedConnectionIsRetriedWithTheSavedToken() = runTest {
        val client = client()
        client.connect()
        runCurrent()
        transport.current.receive(ServerMessage.Welcome("token-1", profile, serverTime = 0))
        runCurrent()

        transport.current.drop()
        runCurrent()
        assertEquals(ConnectionStatus.RECONNECTING, client.state.value.connection)
        assertFalse(client.send(ClientMessage.Move(4)))

        advanceTimeBy(1.seconds)
        runCurrent()
        assertEquals(2, transport.sessions.size)
        assertEquals(ClientMessage.Hello("token-1", "Fox#4821", 2, Platform.ANDROID), transport.current.sent.first())
    }

    @Test
    fun failedAttemptsBackOff() = runTest {
        val client = client()
        transport.failNext = true
        client.connect()
        runCurrent()
        assertEquals(0, transport.sessions.size)
        assertEquals(ConnectionStatus.RECONNECTING, client.state.value.connection)

        advanceTimeBy(1.seconds)
        runCurrent()
        assertEquals(1, transport.sessions.size)
    }

    @Test
    fun aFailedAddressFallsBackToTheNextOneRightAway() = runTest {
        urls = listOf("ws://first/ws", "ws://second/ws")
        val client = client()
        transport.failNext = true
        client.connect()
        runCurrent()
        assertEquals(listOf("ws://first/ws", "ws://second/ws"), transport.opened)
        transport.current.receive(ServerMessage.Welcome("token-1", profile, serverTime = 0))
        runCurrent()
        assertEquals(ConnectionStatus.CONNECTED, client.state.value.connection)

        transport.current.drop()
        advanceTimeBy(1.seconds)
        runCurrent()
        assertEquals("ws://second/ws", transport.opened.last())
    }

    @Test
    fun anOutdatedAppStopsTrying() = runTest {
        val client = client()
        client.connect()
        runCurrent()
        transport.current.receive(ServerMessage.Error(ErrorCode.UPDATE_REQUIRED))
        transport.current.drop()
        runCurrent()
        advanceTimeBy(10.seconds)
        runCurrent()

        assertEquals(ConnectionStatus.UPDATE_REQUIRED, client.state.value.connection)
        assertEquals(1, transport.sessions.size)
    }

    @Test
    fun messagesSentRightBeforeDisconnectingStillReachTheServer() = runTest {
        val client = client()
        client.connect()
        runCurrent()
        transport.current.receive(ServerMessage.Welcome("token-1", profile, serverTime = 0))
        runCurrent()

        client.send(ClientMessage.Leave)
        client.disconnect()
        runCurrent()
        assertEquals(ClientMessage.Leave, transport.current.sent.last())
        assertTrue(transport.current.closed)
    }

    @Test
    fun disconnectingClosesTheSessionAndResetsTheState() = runTest {
        val client = client()
        client.connect()
        runCurrent()
        transport.current.receive(ServerMessage.Welcome("token-1", profile, serverTime = 0))
        runCurrent()

        client.disconnect()
        runCurrent()
        assertTrue(transport.current.closed)
        assertEquals(OnlineState(), client.state.value)
        advanceTimeBy(10.seconds)
        assertEquals(1, transport.sessions.size)
    }

    @Test
    fun resumingWithNothingToResumeDisconnects() = runTest {
        val client = client()
        client.resume(window = 3.seconds)
        runCurrent()
        transport.current.receive(ServerMessage.Welcome("token-1", profile, serverTime = 0))
        runCurrent()

        advanceTimeBy(3.seconds)
        runCurrent()
        assertTrue(transport.current.closed)
        assertEquals(ConnectionStatus.IDLE, client.state.value.connection)
    }

    @Test
    fun resumingIntoARoomStaysConnected() = runTest {
        val client = client()
        client.resume(window = 3.seconds)
        runCurrent()
        transport.current.receive(ServerMessage.Welcome("token-1", profile, serverTime = 0))
        transport.current.receive(ServerMessage.RoomState(RoomView("K7Q4ZP", profile, null, RoomSettings(), expiresAt = 1)))
        runCurrent()

        advanceTimeBy(3.seconds)
        runCurrent()
        assertFalse(transport.current.closed)
        assertEquals(ConnectionStatus.CONNECTED, client.state.value.connection)
    }
}
