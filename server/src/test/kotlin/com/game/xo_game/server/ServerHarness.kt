package com.game.xo_game.server

import com.game.xo_game.core.protocol.ClientMessage
import com.game.xo_game.core.protocol.Platform
import com.game.xo_game.core.protocol.PlayerInfo
import com.game.xo_game.core.protocol.ServerMessage
import kotlinx.coroutines.test.TestScope
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.fail

class ServerHarness(private val test: TestScope, timings: ServerTimings = ServerTimings()) {
    val server = GameServer(
        guests = InMemoryGuestStore(Random(1)),
        scope = test.backgroundScope,
        clock = { test.testScheduler.currentTime },
        random = Random(2),
        timings = timings,
    )

    val now: Long get() = test.testScheduler.currentTime

    suspend fun connect(name: String, token: String? = null, platform: Platform = Platform.WEB): TestClient {
        val client = TestClient(server, Connection())
        client.send(ClientMessage.Hello(token, name, avatar = 1, platform = platform))
        client.welcome = client.expect<ServerMessage.Welcome>()
        return client
    }
}

class TestClient(private val server: GameServer, val connection: Connection) {
    lateinit var welcome: ServerMessage.Welcome

    val info: PlayerInfo get() = welcome.profile
    val token: String get() = welcome.token

    suspend fun send(message: ClientMessage) = server.onMessage(connection, message)

    suspend fun disconnect() = server.onDisconnect(connection)

    fun next(): ServerMessage = connection.messages.tryReceive().getOrNull() ?: fail("No message received")

    inline fun <reified T : ServerMessage> expect(): T = assertIs<T>(next())

    fun expect(message: ServerMessage) = assertEquals(message, next())

    fun expectNothing() {
        val message = connection.messages.tryReceive().getOrNull()
        assertEquals(null, message, "Unexpected message")
    }

    fun drain(): List<ServerMessage> = generateSequence { connection.messages.tryReceive().getOrNull() }.toList()

}
