package com.game.xo_game

import com.game.xo_game.core.protocol.ErrorCode
import com.game.xo_game.core.protocol.ProtocolJson
import com.game.xo_game.core.protocol.ServerMessage
import com.game.xo_game.server.Connection
import com.game.xo_game.server.GameServer
import com.game.xo_game.server.InMemoryGuestStore
import com.game.xo_game.server.SqliteStore
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.pingPeriod
import io.ktor.server.websocket.timeout
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8081
    val store = SqliteStore(System.getenv("XO_DB") ?: "xo.db")
    embeddedServer(Netty, port = port, host = "0.0.0.0") {
        module(GameServer(store, scope = this, matches = store))
    }.start(wait = true)
}

fun Application.module(server: GameServer = GameServer(InMemoryGuestStore(), scope = this)) {
    install(WebSockets) {
        pingPeriod = 15.seconds
        timeout = 15.seconds
        maxFrameSize = 16 * 1024
    }
    routing {
        get("/") {
            call.respondText("XO server")
        }
        webSocket("/ws") {
            val connection = Connection()
            val writer = launch {
                for (message in connection.messages) send(Frame.Text(ProtocolJson.encode(message)))
                close()
            }
            try {
                for (frame in incoming) {
                    if (frame !is Frame.Text) continue
                    val message = ProtocolJson.decodeClient(frame.readText())
                    if (message == null) {
                        connection.send(ServerMessage.Error(ErrorCode.BAD_MESSAGE))
                    } else {
                        server.onMessage(connection, message)
                    }
                }
            } finally {
                server.onDisconnect(connection)
                connection.close()
                writer.join()
            }
        }
    }
}
