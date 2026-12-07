package com.game.xo_game.ui.online

import androidx.compose.runtime.Composable

internal class RoomCodeActions(
    val copy: (String) -> Unit,
    val share: (String) -> Unit,
    val paste: suspend () -> String?,
)

@Composable
internal expect fun rememberRoomCodeActions(): RoomCodeActions
