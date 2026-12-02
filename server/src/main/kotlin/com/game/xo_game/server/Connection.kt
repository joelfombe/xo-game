package com.game.xo_game.server

import com.game.xo_game.core.protocol.Platform
import com.game.xo_game.core.protocol.PlayerInfo
import com.game.xo_game.core.protocol.ServerMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel

class Connection {
    private val outbox = Channel<ServerMessage>(Channel.UNLIMITED)

    val messages: ReceiveChannel<ServerMessage> get() = outbox

    var guest: Guest? = null
    var platform: Platform = Platform.WEB

    val player: PlayerInfo?
        get() = guest?.let { PlayerInfo(it.id, it.name, it.avatar, platform) }

    fun send(message: ServerMessage) {
        outbox.trySend(message)
    }

    fun close() {
        outbox.close()
    }
}
