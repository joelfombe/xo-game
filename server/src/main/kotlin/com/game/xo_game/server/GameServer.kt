package com.game.xo_game.server

import com.game.xo_game.core.protocol.ClientMessage
import com.game.xo_game.core.protocol.ErrorCode
import com.game.xo_game.core.protocol.PROTOCOL_VERSION
import com.game.xo_game.core.protocol.ServerMessage
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class GameServer(
    private val guests: GuestStore,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val mutex = Mutex()
    private val online = mutableMapOf<String, Connection>()

    suspend fun onMessage(connection: Connection, message: ClientMessage) = mutex.withLock {
        if (message is ClientMessage.Hello) return@withLock hello(connection, message)
        if (connection.guest == null) return@withLock connection.send(ServerMessage.Error(ErrorCode.NOT_SIGNED_IN))
    }

    suspend fun onDisconnect(connection: Connection) = mutex.withLock {
        val guest = connection.guest ?: return@withLock
        if (online[guest.id] === connection) online.remove(guest.id)
    }

    private fun hello(connection: Connection, hello: ClientMessage.Hello) {
        if (hello.version != PROTOCOL_VERSION) {
            connection.send(ServerMessage.Error(ErrorCode.UPDATE_REQUIRED))
            return connection.close()
        }
        if (connection.guest != null) return connection.send(ServerMessage.Error(ErrorCode.BAD_MESSAGE))
        val guest = hello.token?.let(guests::findByToken) ?: guests.create(hello.name, hello.avatar)
            ?: return connection.send(ServerMessage.Error(ErrorCode.INVALID_PROFILE))
        connection.guest = guest
        connection.platform = hello.platform
        online.put(guest.id, connection)?.close()
        connection.send(ServerMessage.Welcome(guest.token, checkNotNull(connection.player), clock()))
    }
}
