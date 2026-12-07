package com.game.xo_game.server

import com.game.xo_game.core.protocol.PlayerInfo
import com.game.xo_game.core.protocol.RoomSettings
import com.game.xo_game.core.protocol.RoomView
import com.game.xo_game.core.protocol.ServerMessage
import kotlinx.coroutines.Job

class Player(var info: PlayerInfo) {
    val id: String get() = info.id
    var connection: Connection? = null
    var room: Room? = null
    var match: MatchSession? = null
    var lastMatch: MatchSession? = null
    var lastEmoteAt: Long? = null
    var graceJob: Job? = null
    var graceDeadline: Long? = null

    val isConnected: Boolean get() = connection != null

    fun send(message: ServerMessage) {
        connection?.send(message)
    }
}

class Room(val code: String, val host: Player, val settings: RoomSettings) {
    var guest: Player? = null
    var expiresAt: Long? = null
    var expiryJob: Job? = null

    val players: List<Player> get() = listOfNotNull(host, guest)

    fun view(): RoomView = RoomView(code, host.info, guest?.info, settings, expiresAt)

    fun broadcast(message: ServerMessage) = players.forEach { it.send(message) }
}
