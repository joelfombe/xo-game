package com.game.xo_game.network

import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.core.protocol.ClientMessage
import com.game.xo_game.core.protocol.ErrorCode
import com.game.xo_game.core.protocol.Platform
import com.game.xo_game.core.protocol.ProtocolJson
import com.game.xo_game.core.protocol.Reaction
import com.game.xo_game.core.protocol.ServerMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

class OnlineClient(
    private val transport: Transport,
    private val sessionStore: SessionStore,
    private val profile: () -> PlayerProfile?,
    private val scope: CoroutineScope,
    private val urls: List<String> = serverUrls(),
    private val platform: Platform = currentPlatform,
    private val retryDelays: List<Duration> = listOf(1.seconds, 2.seconds, 4.seconds),
    private val clock: () -> Long = monotonicClock(),
) {
    private val _state = MutableStateFlow(OnlineState())
    val state: StateFlow<OnlineState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<ServerMessage>(extraBufferCapacity = 16)
    val events: SharedFlow<ServerMessage> = _events.asSharedFlow()

    private var outgoing = Channel<ClientMessage>(Channel.UNLIMITED)
    private var job: Job? = null
    private var writer: Job? = null

    fun now(): Long = clock()

    private var keepAlive = false
    private var urlIndex = 0

    fun connect() {
        keepAlive = true
        start()
    }

    fun resume(window: Duration = 3.seconds) {
        if (job?.isActive == true) return
        keepAlive = false
        start()
        scope.launch {
            delay(window)
            val current = _state.value
            if (!keepAlive && current.room == null && current.match == null && current.searchingSince == null) disconnect()
        }
    }

    private fun start() {
        if (job?.isActive == true) return
        job = scope.launch { run() }
    }

    fun reconnect() {
        if (job?.isActive != true) return
        job?.cancel()
        job = null
        start()
    }

    fun disconnect() {
        keepAlive = false
        val running = job
        job = null
        _state.value = OnlineState()
        outgoing.close()
        val pending = writer ?: return run { running?.cancel() }
        if (running == null) return
        scope.launch {
            withTimeoutOrNull(FLUSH_TIMEOUT) { pending.join() }
            running.cancel()
        }
    }

    fun send(message: ClientMessage): Boolean {
        if (!_state.value.isConnected) return false
        return outgoing.trySend(message).isSuccess
    }

    fun clearGame() = _state.update { it.clearGame() }

    fun react(reaction: Reaction) {
        if (!send(ClientMessage.Emote(reaction))) return
        _state.update { it.copy(yourReaction = reaction, yourReactionUntil = clock() + REACTION_SHOWN_MILLIS) }
    }

    fun requestRematch() {
        if (!send(ClientMessage.Rematch(accept = true))) return
        _state.update { it.copy(rematch = RematchStatus.REQUESTED, rematchOffer = null, rematchOfferEndsAt = null) }
    }

    fun declineRematch() {
        send(ClientMessage.Rematch(accept = false))
        _state.update { it.copy(rematch = RematchStatus.CLOSED, rematchOffer = null, rematchOfferEndsAt = null) }
    }

    fun startSearch() {
        connect()
        _state.update { it.copy(searchingSince = it.searchingSince ?: clock()) }
        send(ClientMessage.QuickMatch)
    }

    fun cancelSearch() {
        send(ClientMessage.CancelQueue)
        _state.update { it.copy(searchingSince = null) }
    }

    private suspend fun run() {
        val self = currentCoroutineContext().job
        var attempt = 0
        while (true) {
            _state.update {
                it.copy(connection = if (attempt == 0) ConnectionStatus.CONNECTING else ConnectionStatus.RECONNECTING)
            }
            var welcomed = false
            val updateRequired = runCatchingSession {
                attempt = 0
                welcomed = true
            }
            if (job !== self) return
            if (updateRequired) {
                _state.update { it.copy(connection = ConnectionStatus.UPDATE_REQUIRED) }
                return
            }
            _state.update { it.copy(connection = ConnectionStatus.RECONNECTING) }
            if (!welcomed) {
                urlIndex = (urlIndex + 1) % urls.size
                if (urlIndex != 0) continue
            }
            delay(retryDelays[attempt.coerceAtMost(retryDelays.lastIndex)])
            attempt++
        }
    }

    private suspend fun runCatchingSession(onWelcome: () -> Unit): Boolean = try {
        session(onWelcome)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }

    private suspend fun session(onWelcome: () -> Unit): Boolean = coroutineScope {
        val me = profile() ?: return@coroutineScope false
        val session = transport.open(urls[urlIndex % urls.size])
        val queue = Channel<ClientMessage>(Channel.UNLIMITED)
        outgoing = queue
        val writer = launch {
            for (message in queue) session.send(ProtocolJson.encode(message))
        }
        this@OnlineClient.writer = writer
        try {
            session.send(ProtocolJson.encode(ClientMessage.Hello(sessionStore.token, me.name, me.avatar, platform)))
            var updateRequired = false
            session.incoming.collect { text ->
                if (queue.isClosedForSend) return@collect
                val message = ProtocolJson.decodeServer(text) ?: return@collect
                if (message is ServerMessage.Welcome) {
                    sessionStore.token = message.token
                    onWelcome()
                }
                if (message == ServerMessage.Error(ErrorCode.UPDATE_REQUIRED)) updateRequired = true
                _state.update { it.reduce(message, clock()) }
                if (message is ServerMessage.Welcome && _state.value.searchingSince != null) {
                    outgoing.trySend(ClientMessage.QuickMatch)
                }
                _events.tryEmit(message)
            }
            updateRequired
        } finally {
            writer.cancel()
            if (isActive) _state.update { it.copy(connection = ConnectionStatus.RECONNECTING) }
            withContext(NonCancellable) { runCatching { session.close() } }
        }
    }
}

private val FLUSH_TIMEOUT = 1.seconds

private fun monotonicClock(): () -> Long {
    val start = TimeSource.Monotonic.markNow()
    return { start.elapsedNow().inWholeMilliseconds }
}
