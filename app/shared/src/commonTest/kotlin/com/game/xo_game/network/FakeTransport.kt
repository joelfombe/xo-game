package com.game.xo_game.network

import com.game.xo_game.core.protocol.ClientMessage
import com.game.xo_game.core.protocol.ProtocolJson
import com.game.xo_game.core.protocol.ServerMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow

class FakeTransport : Transport {
    val sessions = mutableListOf<FakeSession>()
    var failNext = false
    val opened = mutableListOf<String>()

    override suspend fun open(url: String): TransportSession {
        opened += url
        if (failNext) {
            failNext = false
            error("Connection refused")
        }
        return FakeSession().also { sessions += it }
    }

    val current: FakeSession get() = sessions.last()
}

class FakeSession : TransportSession {
    private val inbox = Channel<String>(Channel.UNLIMITED)
    val sent = mutableListOf<ClientMessage>()
    var closed = false

    override val incoming: Flow<String> = inbox.consumeAsFlow()

    override suspend fun send(text: String) {
        sent += checkNotNull(ProtocolJson.decodeClient(text))
    }

    override suspend fun close() {
        closed = true
        inbox.close()
    }

    fun receive(message: ServerMessage) {
        inbox.trySend(ProtocolJson.encode(message))
    }

    fun drop() {
        inbox.close()
    }
}

class MemorySessionStore(override var token: String? = null) : SessionStore {
    override fun clear() {
        token = null
    }
}
