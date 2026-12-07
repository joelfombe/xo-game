package com.game.xo_game.server

import com.game.xo_game.core.protocol.ClientMessage
import com.game.xo_game.core.protocol.ErrorCode
import com.game.xo_game.core.protocol.HostMark
import com.game.xo_game.core.protocol.MatchEndReason
import com.game.xo_game.core.protocol.MatchMode
import com.game.xo_game.core.protocol.MatchResult
import com.game.xo_game.core.protocol.PROTOCOL_VERSION
import com.game.xo_game.core.protocol.PlayerInfo
import com.game.xo_game.core.protocol.ProfileView
import com.game.xo_game.core.protocol.Reaction
import com.game.xo_game.core.protocol.RoomClosedReason
import com.game.xo_game.core.protocol.RoomCode
import com.game.xo_game.core.protocol.RoomSettings
import com.game.xo_game.core.protocol.ServerMessage
import com.game.xo_game.core.protocol.snapshot
import com.game.xo_game.core.protocol.toErrorCode
import com.game.xo_game.core.protocol.toScore
import com.game.xo_game.core.series.MoveTimeLimit
import com.game.xo_game.core.series.Seat
import com.game.xo_game.core.series.SeriesLength
import com.game.xo_game.core.series.Series
import com.game.xo_game.core.series.SeriesResult
import com.game.xo_game.core.series.SeriesStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class GameServer(
    private val guests: GuestStore,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
    private val random: Random = Random.Default,
    private val timings: ServerTimings = ServerTimings(),
    private val matches: MatchStore = InMemoryMatchStore(),
) {
    private val mutex = Mutex()
    private val players = mutableMapOf<String, Player>()
    private val rooms = mutableMapOf<String, Room>()
    private val queue = LinkedHashSet<Player>()

    suspend fun onMessage(connection: Connection, message: ClientMessage) = mutex.withLock {
        if (message is ClientMessage.Hello) return@withLock hello(connection, message)
        val player = connection.guest?.let { players[it.id] }?.takeIf { it.connection === connection }
            ?: return@withLock connection.send(ServerMessage.Error(ErrorCode.NOT_SIGNED_IN))
        when (message) {
            is ClientMessage.CreateRoom -> createRoom(player, message.settings)
            is ClientMessage.JoinRoom -> joinRoom(player, message.code)
            ClientMessage.StartMatch -> startMatch(player)
            ClientMessage.QuickMatch -> quickMatch(player)
            ClientMessage.CancelQueue -> queue.remove(player)
            is ClientMessage.Move -> inMatch(player) { match -> match.series.play(match.seatOf(player), message.cell) }
            ClientMessage.Resign -> inMatch(player) { match -> match.series.resign(match.seatOf(player)) }
            is ClientMessage.Rematch -> rematch(player, message.accept)
            ClientMessage.Leave -> leave(player)
            is ClientMessage.Emote -> emote(player, message.emote)
            ClientMessage.GetProfile -> sendProfile(player, checkNotNull(connection.guest))
            is ClientMessage.Hello -> Unit
        }
    }

    suspend fun onDisconnect(connection: Connection) = mutex.withLock {
        val player = connection.guest?.let { players[it.id] } ?: return@withLock
        if (player.connection !== connection) return@withLock
        player.connection = null
        queue.remove(player)
        abandonRematch(player)
        player.graceDeadline = clock() + timings.reconnectGrace.inWholeMilliseconds
        player.graceJob = after(timings.reconnectGrace) { expireGrace(player) }
        player.match?.let { match ->
            pauseClock(match)
            match.opponentOf(player).send(ServerMessage.OpponentDisconnected(checkNotNull(player.graceDeadline), clock()))
        }
    }

    private fun hello(connection: Connection, hello: ClientMessage.Hello) {
        if (hello.version != PROTOCOL_VERSION) {
            connection.send(ServerMessage.Error(ErrorCode.UPDATE_REQUIRED))
            return connection.close()
        }
        if (connection.guest != null) return connection.send(ServerMessage.Error(ErrorCode.BAD_MESSAGE))
        val known = hello.token?.let(guests::findByToken)
        val guest = when {
            known == null -> guests.create(hello.name, hello.avatar)
            known.name != hello.name || known.avatar != hello.avatar -> guests.update(known, hello.name, hello.avatar) ?: known
            else -> known
        } ?: return connection.send(ServerMessage.Error(ErrorCode.INVALID_PROFILE))
        connection.guest = guest
        val info = PlayerInfo(guest.id, guest.name, guest.avatar, hello.platform)
        val player = players.getOrPut(guest.id) { Player(info) }
        player.info = info
        player.connection?.close()
        player.connection = connection
        val wasAway = player.graceJob != null
        player.graceJob?.cancel()
        player.graceJob = null
        player.graceDeadline = null
        connection.send(ServerMessage.Welcome(guest.token, info, clock()))
        val match = player.match
        if (match != null) {
            rejoinMatch(player, match, wasAway)
        } else {
            player.room?.let { room -> player.send(ServerMessage.RoomState(room.view())) }
        }
    }

    private fun rejoinMatch(player: Player, match: MatchSession, wasAway: Boolean) {
        val opponent = match.opponentOf(player)
        player.send(ServerMessage.MatchStarted(match.info(player)))
        if (wasAway) opponent.send(ServerMessage.OpponentReconnected)
        opponent.graceDeadline?.let { player.send(ServerMessage.OpponentDisconnected(it, clock())) }
        resumeClock(match)
        if (match.deadline != null) broadcastState(match) else player.send(stateOf(match))
    }

    private fun createRoom(player: Player, settings: RoomSettings) {
        abandonRematch(player)
        if (player.room != null) return player.send(ServerMessage.Error(ErrorCode.ALREADY_PLAYING))
        val code = generateSequence { RoomCode.generate(random) }.first { it !in rooms }
        val room = Room(code, player, settings)
        rooms[code] = room
        player.room = room
        waitForGuest(room)
        player.send(ServerMessage.RoomState(room.view()))
    }

    private fun joinRoom(player: Player, input: String) {
        abandonRematch(player)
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

    private fun startMatch(player: Player) {
        val room = player.room ?: return player.send(ServerMessage.Error(ErrorCode.NOT_PLAYING))
        if (player !== room.host) return player.send(ServerMessage.Error(ErrorCode.NOT_HOST))
        if (player.match != null) return player.send(ServerMessage.Error(ErrorCode.ALREADY_PLAYING))
        val guest = room.guest ?: return player.send(ServerMessage.Error(ErrorCode.ROOM_NOT_READY))
        val hostSeatHoldsX = when (room.settings.hostMark) {
            HostMark.X -> true
            HostMark.O -> false
            HostMark.RANDOM -> random.nextBoolean()
        }
        beginMatch(
            mode = MatchMode.ROOM,
            first = room.host,
            second = guest,
            length = room.settings.length,
            timeLimit = room.settings.timeLimit,
            firstXSeat = if (hostSeatHoldsX) Seat.FIRST else Seat.SECOND,
        )
    }

    private fun quickMatch(player: Player) {
        if (player.match != null || player.room != null) return player.send(ServerMessage.Error(ErrorCode.ALREADY_PLAYING))
        if (player in queue) return
        abandonRematch(player)
        val opponent = queue.firstOrNull { it.isConnected } ?: run {
            queue.add(player)
            return
        }
        queue.remove(opponent)
        beginMatch(
            mode = MatchMode.QUICK_MATCH,
            first = opponent,
            second = player,
            length = SeriesLength.SINGLE_GAME,
            timeLimit = MoveTimeLimit.ONLINE_DEFAULT,
            firstXSeat = if (random.nextBoolean()) Seat.FIRST else Seat.SECOND,
        )
    }

    private fun beginMatch(
        mode: MatchMode,
        first: Player,
        second: Player,
        length: SeriesLength,
        timeLimit: MoveTimeLimit,
        firstXSeat: Seat,
    ) {
        val match = MatchSession(
            id = UUID.randomUUID().toString(),
            mode = mode,
            first = first,
            second = second,
            timeLimit = timeLimit,
            series = Series.start(length, firstXSeat),
        )
        match.players.forEach { it.match = match }
        match.players.forEach { it.send(ServerMessage.MatchStarted(match.info(it))) }
        if (mode == MatchMode.QUICK_MATCH) {
            broadcastState(match)
            match.introJob = after(timings.matchIntro) {
                match.introJob = null
                startTurnClock(match)
                broadcastState(match)
            }
        } else {
            startTurnClock(match)
            broadcastState(match)
        }
    }

    private fun inMatch(player: Player, action: (MatchSession) -> SeriesResult) {
        val match = player.match ?: return player.send(ServerMessage.Error(ErrorCode.NOT_PLAYING))
        if (match.introJob != null) return player.send(ServerMessage.Error(ErrorCode.NOT_YOUR_TURN))
        when (val result = action(match)) {
            is SeriesResult.Rejected -> player.send(ServerMessage.Error(result.error.toErrorCode()))
            is SeriesResult.Accepted -> apply(match, result.series)
        }
    }

    private fun apply(match: MatchSession, series: Series) {
        match.series = series
        when (series.status) {
            SeriesStatus.Playing -> {
                startTurnClock(match)
                broadcastState(match)
            }
            is SeriesStatus.GameFinished -> {
                stopClock(match)
                broadcastState(match)
                match.nextGameJob = after(timings.nextGameDelay) {
                    match.nextGameJob = null
                    match.series = match.series.nextGame()
                    startTurnClock(match)
                    broadcastState(match)
                }
            }
            is SeriesStatus.SeriesFinished -> {
                stopClock(match)
                broadcastState(match)
                endMatch(match, MatchEndReason.DECIDED)
            }
        }
    }

    private fun forfeit(player: Player, match: MatchSession, reason: MatchEndReason) {
        val result = match.series.forfeit(match.seatOf(player)) as? SeriesResult.Accepted ?: return
        match.series = result.series
        endMatch(match, reason)
    }

    private fun endMatch(match: MatchSession, reason: MatchEndReason) {
        match.cancelJobs()
        val status = match.series.status as SeriesStatus.SeriesFinished
        match.broadcast(ServerMessage.MatchEnded(MatchResult(status.winner, reason, match.series.score.toScore())))
        matches.record(
            MatchRecord(match.id, match.mode, match.series.length, match.first.info, match.second.info, status.winner, clock()),
        )
        match.players.forEach { it.match = null }
        if (reason == MatchEndReason.DECIDED) match.players.forEach { it.lastMatch = match }
        match.first.room?.let { room ->
            room.expiryJob?.cancel()
            rooms.remove(room.code)
            room.players.forEach { it.room = null }
        }
    }

    private fun rematch(player: Player, accept: Boolean) {
        val last = player.lastMatch ?: return player.send(ServerMessage.Error(ErrorCode.NOT_PLAYING))
        val opponent = last.opponentOf(player)
        if (!accept) return abandonRematch(player)
        if (opponent.lastMatch !== last || !opponent.isConnected) return abandonRematch(player)
        when (last.rematchFrom) {
            null -> {
                last.rematchFrom = player
                val deadline = clock() + timings.rematchWindow.inWholeMilliseconds
                opponent.send(ServerMessage.RematchOffer(player.info, deadline, clock()))
                last.rematchJob = after(timings.rematchWindow) { abandonRematch(opponent) }
            }
            opponent -> {
                last.rematchJob?.cancel()
                last.players.forEach { it.lastMatch = null }
                beginMatch(
                    mode = last.mode,
                    first = last.first,
                    second = last.second,
                    length = last.series.length,
                    timeLimit = last.timeLimit,
                    firstXSeat = last.series.xSeat.other,
                )
            }
            else -> Unit
        }
    }

    private fun sendProfile(player: Player, guest: Guest) {
        val history = matches.historyOf(player.id)
        val view = ProfileView(statsOf(history), history.takeLast(HISTORY_SIZE).reversed(), guest.createdAt, clock())
        player.send(ServerMessage.Profile(view))
    }

    private fun emote(player: Player, emote: Reaction) {
        val match = player.match ?: player.lastMatch ?: return player.send(ServerMessage.Error(ErrorCode.NOT_PLAYING))
        val now = clock()
        val last = player.lastEmoteAt
        if (last != null && now - last < timings.emoteInterval.inWholeMilliseconds) return
        player.lastEmoteAt = now
        match.opponentOf(player).send(ServerMessage.EmoteReceived(emote))
    }

    private fun abandonRematch(player: Player) {
        val last = player.lastMatch ?: return
        last.rematchJob?.cancel()
        last.rematchJob = null
        last.rematchFrom = null
        last.players.forEach { participant ->
            if (participant.lastMatch === last) {
                participant.lastMatch = null
                if (participant !== player) participant.send(ServerMessage.RematchDeclined)
            }
        }
    }

    private fun stateOf(match: MatchSession): ServerMessage =
        ServerMessage.MatchState(match.series.snapshot(match.deadline, clock()))

    private fun broadcastState(match: MatchSession) = match.broadcast(stateOf(match))

    private fun startTurnClock(match: MatchSession, millis: Long? = match.moveTimeMillis) {
        stopClock(match)
        if (match.series.status !is SeriesStatus.Playing || millis == null) return
        if (match.players.any { !it.isConnected }) {
            match.pausedRemaining = millis
            return
        }
        match.deadline = clock() + millis
        match.clockJob = after(millis.milliseconds) {
            match.clockJob = null
            match.series.timeout(random).let { it as? SeriesResult.Accepted }?.let { apply(match, it.series) }
        }
    }

    private fun stopClock(match: MatchSession) {
        match.clockJob?.cancel()
        match.clockJob = null
        match.deadline = null
        match.pausedRemaining = null
    }

    private fun pauseClock(match: MatchSession) {
        val deadline = match.deadline ?: return
        val remaining = (deadline - clock()).coerceAtLeast(0)
        stopClock(match)
        match.pausedRemaining = remaining
    }

    private fun resumeClock(match: MatchSession) {
        val remaining = match.pausedRemaining ?: return
        if (match.players.any { !it.isConnected } || match.introJob != null) return
        startTurnClock(match, remaining)
    }

    private fun leave(player: Player) {
        if (queue.remove(player)) return
        if (player.lastMatch != null) return abandonRematch(player)
        player.match?.let { return forfeit(player, it, MatchEndReason.FORFEIT) }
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
        player.graceDeadline = null
        val match = player.match
        if (match != null) forfeit(player, match, MatchEndReason.DISCONNECTED) else if (player.room != null) leave(player)
        players.remove(player.id)
    }

    private fun after(duration: Duration, action: () -> Unit): Job = scope.launch {
        delay(duration)
        mutex.withLock { action() }
    }
}

private const val HISTORY_SIZE = 20
