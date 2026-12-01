package com.game.xo_game

import com.game.xo_game.core.protocol.ClientMessage
import com.game.xo_game.core.protocol.ProtocolJson
import com.game.xo_game.core.protocol.ServerMessage
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.websocket.Frame
import io.ktor.websocket.WebSocketSession
import io.ktor.websocket.readText
import kotlinx.coroutines.withTimeout

fun ApplicationTestBuilder.wsClient(): HttpClient = createClient { install(WebSockets) }

suspend fun <T> HttpClient.session(block: suspend DefaultClientWebSocketSession.() -> T): T {
    var result: Result<T>? = null
    webSocket("/ws") { result = runCatching { block() } }
    return checkNotNull(result).getOrThrow()
}

suspend fun WebSocketSession.sendMessage(message: ClientMessage) {
    send(Frame.Text(ProtocolJson.encode(message)))
}

suspend fun WebSocketSession.receiveMessage(): ServerMessage = withTimeout(5_000) {
    val frame = incoming.receive() as Frame.Text
    checkNotNull(ProtocolJson.decodeServer(frame.readText()))
}
