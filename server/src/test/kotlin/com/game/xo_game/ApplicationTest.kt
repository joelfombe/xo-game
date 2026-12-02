package com.game.xo_game

import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.protocol.ClientMessage
import com.game.xo_game.core.protocol.ErrorCode
import com.game.xo_game.core.protocol.Platform
import com.game.xo_game.core.protocol.RoomSettings
import com.game.xo_game.core.protocol.ServerMessage
import com.game.xo_game.server.GameServer
import com.game.xo_game.server.InMemoryGuestStore
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.channels.ClosedReceiveChannelException
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotEquals

class ApplicationTest {

    private val hello = ClientMessage.Hello(token = null, name = "Fox#4821", avatar = 2, platform = Platform.ANDROID)

    @Test
    fun rootAnswers() = serverTest {
        val response = client.get("/")
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("XO server", response.bodyAsText())
    }

    @Test
    fun helloWithoutTokenCreatesAGuest() = serverTest {
        wsClient().webSocket("/ws") {
            sendMessage(hello)
            val welcome = assertIs<ServerMessage.Welcome>(receiveMessage())
            assertEquals("Fox#4821", welcome.profile.name)
            assertEquals(2, welcome.profile.avatar)
            assertEquals(Platform.ANDROID, welcome.profile.platform)
            assertEquals(NOW, welcome.serverTime)
        }
    }

    @Test
    fun theTokenResumesTheSameProfile() = serverTest {
        val first = wsClient().session { sendMessage(hello); assertIs<ServerMessage.Welcome>(receiveMessage()) }
        val again = wsClient().session {
            sendMessage(hello.copy(token = first.token, name = "Other", platform = Platform.WEB))
            assertIs<ServerMessage.Welcome>(receiveMessage())
        }
        assertEquals(first.profile.id, again.profile.id)
        assertEquals("Fox#4821", again.profile.name)
        assertEquals(Platform.WEB, again.profile.platform)
    }

    @Test
    fun anUnknownTokenCreatesANewGuest() = serverTest {
        val welcome = wsClient().session {
            sendMessage(hello.copy(token = "forgotten"))
            assertIs<ServerMessage.Welcome>(receiveMessage())
        }
        assertNotEquals("forgotten", welcome.token)
    }

    @Test
    fun messagesBeforeHelloAreRejected() = serverTest {
        wsClient().webSocket("/ws") {
            sendMessage(ClientMessage.QuickMatch)
            assertEquals(ServerMessage.Error(ErrorCode.NOT_SIGNED_IN), receiveMessage())
        }
    }

    @Test
    fun malformedMessagesAreRejected() = serverTest {
        wsClient().webSocket("/ws") {
            send(Frame.Text("""{"type":"Teleport"}"""))
            assertEquals(ServerMessage.Error(ErrorCode.BAD_MESSAGE), receiveMessage())
        }
    }

    @Test
    fun anInvalidProfileIsRejected() = serverTest {
        wsClient().webSocket("/ws") {
            sendMessage(hello.copy(name = "x"))
            assertEquals(ServerMessage.Error(ErrorCode.INVALID_PROFILE), receiveMessage())
            sendMessage(hello.copy(avatar = 9))
            assertEquals(ServerMessage.Error(ErrorCode.INVALID_PROFILE), receiveMessage())
        }
    }

    @Test
    fun anOldClientIsAskedToUpdateAndDisconnected() = serverTest {
        wsClient().webSocket("/ws") {
            sendMessage(hello.copy(version = 0))
            assertEquals(ServerMessage.Error(ErrorCode.UPDATE_REQUIRED), receiveMessage())
            assertFailsWith<ClosedReceiveChannelException> { withTimeout(5_000) { incoming.receive() } }
        }
    }

    @Test
    fun aSecondConnectionReplacesTheFirst() = serverTest {
        val client = wsClient()
        client.webSocket("/ws") {
            sendMessage(hello)
            val welcome = assertIs<ServerMessage.Welcome>(receiveMessage())
            client.session {
                sendMessage(hello.copy(token = welcome.token))
                assertIs<ServerMessage.Welcome>(receiveMessage())
            }
            assertFailsWith<ClosedReceiveChannelException> { withTimeout(5_000) { incoming.receive() } }
        }
    }

    @Test
    fun twoClientsPlayInARoomOverWebSockets() = serverTest {
        val client = wsClient()
        client.webSocket("/ws") {
            val host = this
            host.sendMessage(hello)
            assertIs<ServerMessage.Welcome>(host.receiveMessage())
            host.sendMessage(ClientMessage.CreateRoom(RoomSettings()))
            val code = assertIs<ServerMessage.RoomState>(host.receiveMessage()).room.code

            client.session {
                sendMessage(hello.copy(name = "Owl", platform = Platform.WEB))
                assertIs<ServerMessage.Welcome>(receiveMessage())
                sendMessage(ClientMessage.JoinRoom(code))
                assertEquals(Platform.WEB, assertIs<ServerMessage.RoomState>(receiveMessage()).room.guest?.platform)
                assertIs<ServerMessage.RoomState>(host.receiveMessage())

                host.sendMessage(ClientMessage.StartMatch)
                val match = assertIs<ServerMessage.MatchStarted>(receiveMessage()).match
                assertIs<ServerMessage.MatchStarted>(host.receiveMessage())
                val state = assertIs<ServerMessage.MatchState>(receiveMessage()).state
                assertIs<ServerMessage.MatchState>(host.receiveMessage())

                val mover = if (state.turn == match.you) this else host
                mover.sendMessage(ClientMessage.Move(4))
                val after = assertIs<ServerMessage.MatchState>(receiveMessage()).state
                assertEquals(Mark.X, after.board[4])
            }
        }
    }

    @Test
    fun repliesAreJsonTaggedWithTheirType() = serverTest {
        wsClient().webSocket("/ws") {
            send(Frame.Text("not json"))
            val frame = assertIs<Frame.Text>(incoming.receive())
            assertEquals("""{"type":"Error","code":"BAD_MESSAGE"}""", frame.readText())
        }
    }
}

private const val NOW = 1_000L

private fun serverTest(block: suspend io.ktor.server.testing.ApplicationTestBuilder.() -> Unit) =
    io.ktor.server.testing.testApplication {
        application { module(GameServer(InMemoryGuestStore(), scope = this, clock = { NOW })) }
        block()
    }
