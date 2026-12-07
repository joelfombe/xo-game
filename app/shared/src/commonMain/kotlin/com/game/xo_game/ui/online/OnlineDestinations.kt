package com.game.xo_game.ui.online

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.core.protocol.ClientMessage
import com.game.xo_game.core.protocol.MatchMode
import com.game.xo_game.core.protocol.RoomClosedReason
import com.game.xo_game.core.protocol.RoomCode
import com.game.xo_game.core.protocol.ServerMessage
import com.game.xo_game.i18n.tr
import com.game.xo_game.match.MatchUiState
import com.game.xo_game.network.OnlineClient
import com.game.xo_game.network.OnlineState
import com.game.xo_game.online.player
import com.game.xo_game.online.secondsUntil
import kotlinx.coroutines.delay
import com.game.xo_game.online.OnlineMatchViewModel
import com.game.xo_game.ui.components.ConfirmDialog
import com.game.xo_game.ui.match.MatchActions
import com.game.xo_game.ui.match.MatchScreen

private fun OnlineClient.leaveOnline() {
    send(ClientMessage.Leave)
    clearGame()
    disconnect()
}

@Composable
fun CreateRoomDestination(client: OnlineClient, profile: PlayerProfile, onRoom: () -> Unit, onBack: () -> Unit) {
    LaunchedEffect(client) { client.connect() }
    val state by client.state.collectAsStateWithLifecycle()
    var pending by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(state.room, pending) {
        if (pending && state.room != null) {
            pending = false
            onRoom()
        }
    }
    LaunchedEffect(client) {
        client.events.collect { if (it is ServerMessage.Error && pending) { pending = false; failed = true } }
    }
    CreateRoomScreen(
        profile = profile,
        connection = state.connection,
        pending = pending,
        failed = failed,
        onCreate = { settings ->
            failed = false
            pending = client.send(ClientMessage.CreateRoom(settings))
        },
        onBack = {
            client.disconnect()
            onBack()
        },
    )
}

@Composable
fun JoinRoomDestination(client: OnlineClient, profile: PlayerProfile, onRoom: () -> Unit, onBack: () -> Unit) {
    LaunchedEffect(client) { client.connect() }
    val state by client.state.collectAsStateWithLifecycle()
    val actions = rememberRoomCodeActions()
    var code by rememberSaveable { mutableStateOf("") }
    var pending by remember { mutableStateOf(false) }
    var notFound by remember { mutableStateOf(false) }
    LaunchedEffect(state.room, pending) {
        if (pending && state.room != null) {
            pending = false
            onRoom()
        }
    }
    LaunchedEffect(client) {
        client.events.collect { message ->
            if (message is ServerMessage.Error && pending) {
                pending = false
                notFound = true
            }
        }
    }
    JoinRoomScreen(
        profile = profile,
        code = code,
        onCodeChange = {
            code = it
            notFound = false
        },
        connection = state.connection,
        pending = pending,
        notFound = notFound,
        onJoin = { pending = client.send(ClientMessage.JoinRoom(code)) },
        onPaste = actions.paste,
        onBack = {
            client.disconnect()
            onBack()
        },
    )
}

@Composable
fun RoomDestination(client: OnlineClient, profile: PlayerProfile, onExit: () -> Unit) {
    LaunchedEffect(client) { client.connect() }
    val state by client.state.collectAsStateWithLifecycle()
    val codeActions = rememberRoomCodeActions()
    val leave = {
        client.leaveOnline()
        onExit()
    }
    val closed = state.roomClosed
    if (closed != null) {
        ConfirmDialog(
            title = if (closed == RoomClosedReason.EXPIRED) tr("Room closed") else tr("The host left"),
            message = if (closed == RoomClosedReason.EXPIRED) {
                tr("Nobody joined in 10 minutes. Create a new room to play.")
            } else {
                tr("The room was closed. Create or join another room to play.")
            },
            confirmText = null,
            dismissText = tr("Back to home"),
            onConfirm = leave,
            onDismiss = leave,
        )
    }
    val room = state.room ?: return
    val invite = tr("Join my XO room with the code {0}", RoomCode.format(room.code))
    RoomScreen(
        profile = profile,
        room = room,
        youAreHost = state.profile?.id == room.host.id,
        connection = state.connection,
        actions = RoomActions(
            onStart = { client.send(ClientMessage.StartMatch) },
            onLeave = leave,
            onCopy = { codeActions.copy(room.code) },
            onShare = { codeActions.share(invite) },
        ),
    )
}

@Composable
private fun rememberIntroSeconds(online: OnlineState, now: () -> Long): Int? {
    val endsAt = online.introEndsAt ?: return null
    if (online.snapshot?.moves?.isNotEmpty() == true || online.result != null) return null
    var seconds by remember(endsAt) { mutableStateOf(secondsUntil(endsAt, now())) }
    LaunchedEffect(endsAt) {
        while (true) {
            seconds = secondsUntil(endsAt, now())
            if (seconds == 0) break
            delay(100)
        }
    }
    return seconds?.takeIf { it > 0 }
}

@Composable
fun OnlineMatchDestination(client: OnlineClient, onHome: () -> Unit, onNewMatch: (MatchMode) -> Unit) {
    val viewModel = viewModel { OnlineMatchViewModel(client) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val exit = { next: () -> Unit ->
        client.clearGame()
        client.disconnect()
        next()
    }
    val online by client.state.collectAsStateWithLifecycle()
    val intro = rememberIntroSeconds(online, client::now)
    val match = online.match
    if (intro != null && match != null) {
        val opponent = match.player(match.you.other)
        val youPlayX = online.snapshot?.xSeat?.let { it == match.you } ?: true
        MatchFoundScreen(
            you = match.player(match.you),
            opponent = opponent,
            youPlayX = youPlayX,
            secondsLeft = intro,
            rematch = online.introIsRematch,
        )
        return
    }
    val current: MatchUiState = state ?: return
    val actions = remember(viewModel, onHome, onNewMatch) {
        MatchActions(
            onCell = viewModel::play,
            onResign = viewModel::resign,
            onLeave = {
                viewModel.leave()
                exit(onHome)
            },
            onRematch = client::requestRematch,
            onDeclineRematch = client::declineRematch,
            onReact = client::react,
            onNewMatch = {
                val mode = client.state.value.match?.mode ?: MatchMode.ROOM
                exit { onNewMatch(mode) }
            },
            onHome = { exit(onHome) },
        )
    }
    MatchScreen(state = current, cues = viewModel.cues, actions = actions)
}
