package com.game.xo_game.server

import com.game.xo_game.core.protocol.ClientMessage
import com.game.xo_game.core.protocol.ErrorCode
import com.game.xo_game.core.protocol.PROTOCOL_VERSION
import com.game.xo_game.core.protocol.PlayerInfo
import com.game.xo_game.core.protocol.RoomClosedReason
import com.game.xo_game.core.protocol.RoomCode
import com.game.xo_game.core.protocol.RoomSettings
import com.game.xo_game.core.protocol.ServerMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.random.Random
import kotlin.time.Duration

class GameServer(
    private val guests: GuestStore,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
    private val random: Random = Random.Default,
    private val timings: ServerTimings = ServerTimings(),
) {
    private val mutex = Mutex()
    private val players = mutableMapOf<String, Player>()
    private val rooms = mutableMapOf<String, Room>()

    suspend fun onMessage(connection: Connection, message: ClientMessage) = mutex.withLock {
        if (message is ClientMessage.Hello) return@withLock hello(connection, message)
        val player = connection.guest?.let { players[it.id] }?.takeIf { it.connection === connection }
            ?: return@withLock connection.send(ServerMessage.Error(ErrorCode.NOT_SIGNED_IN))
        when (message) {
            is ClientMessage.CreateRoom -> createRoom(player, message.settings)
            is ClientMessage.JoinRoom -> joinRoom(player, message.code)
            ClientMessage.Leave -> leave(player)
            else -> Unit
        }
    }

    suspend fun onDisconnect(connection: Connection) = mutex.withLock {
        val player = connection.guest?.let { players[it.id] } ?: return@withLock
        if (player.connection !== connection) return@withLock
        player.connection = null
        player.graceJob = after(timings.reconnectGrace) { expireGrace(player) }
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
        val info = PlayerInfo(guest.id, guest.name, guest.avatar, hello.platform)
        val player = players.getOrPut(guest.id) { Player(info) }
        player.info = info
        player.connection?.close()
        player.connection = connection
        player.graceJob?.cancel()
        player.graceJob = null
        connection.send(ServerMessage.Welcome(guest.token, info, clock()))
        player.room?.let { room -> player.send(ServerMessage.RoomState(room.view())) }
    }

    private fun createRoom(player: Player, settings: RoomSettings) {
        if (player.room != null) return player.send(ServerMessage.Error(ErrorCode.ALREADY_PLAYING))
        val code = generateSequence { RoomCode.generate(random) }.first { it !in rooms }
        val room = Room(code, player, settings)
        rooms[code] = room
        player.room = room
        waitForGuest(room)
        player.send(ServerMessage.RoomState(room.view()))
    }

    private fun joinRoom(player: Player, input: String) {
        if (player.room != null) return player.send(ServerMessage.Error(ErrorCode.ALREADY_PLAYING))
        val room = RoomCode.normalize(input)?.let(rooms::get)?.takeIf { it.guest == null }
            ?: return player.send(ServerMessage.Error(ErrorCode.ROOM_NOT_FOUND))
        room.guest = player
        player.room = room
        room.expiryJob?.cancel()
        room.expiryJob = null
        room.expiresAt = null
        room.broadcast(ServerMessage.RoomState(room.view()))
    }

    private fun leave(player: Player) {
        val room = player.room ?: return player.send(ServerMessage.Error(ErrorCode.NOT_PLAYING))
        if (player === room.host) {
            closeRoom(room, RoomClosedReason.HOST_LEFT)
        } else {
            room.guest = null
            player.room = null
            waitForGuest(room)
            room.host.send(ServerMessage.RoomState(room.view()))
        }
    }

    private fun waitForGuest(room: Room) {
        room.expiresAt = clock() + timings.roomExpiry.inWholeMilliseconds
        room.expiryJob = after(timings.roomExpiry) { closeRoom(room, RoomClosedReason.EXPIRED) }
    }

    private fun closeRoom(room: Room, reason: RoomClosedReason) {
        room.expiryJob?.cancel()
        rooms.remove(room.code)
        room.players.forEach { player ->
            player.room = null
            if (reason == RoomClosedReason.EXPIRED || player !== room.host) player.send(ServerMessage.RoomClosed(reason))
        }
    }

    private fun expireGrace(player: Player) {
        player.graceJob = null
        if (player.room != null) leave(player)
        players.remove(player.id)
    }

    private fun after(duration: Duration, action: () -> Unit): Job = scope.launch {
        delay(duration)
        mutex.withLock { action() }
    }
}
