package com.game.xo_game.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocketSession
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map

interface Transport {
    suspend fun open(url: String): TransportSession
}

interface TransportSession {
    val incoming: Flow<String>
    suspend fun send(text: String)
    suspend fun close()
}

class KtorTransport(private val client: HttpClient = HttpClient { install(WebSockets) }) : Transport {
    override suspend fun open(url: String): TransportSession {
        val session = client.webSocketSession(url)
        return object : TransportSession {
            override val incoming: Flow<String> =
                session.incoming.consumeAsFlow().filterIsInstance<Frame.Text>().map { it.readText() }

            override suspend fun send(text: String) = session.send(Frame.Text(text))

            override suspend fun close() = session.close()
        }
    }
}
