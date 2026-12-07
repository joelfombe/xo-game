package com.game.xo_game.ui.online

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.core.protocol.HostMark
import com.game.xo_game.core.protocol.RoomSettings
import com.game.xo_game.core.series.MoveTimeLimit
import com.game.xo_game.core.series.SeriesLength
import com.game.xo_game.i18n.tr
import com.game.xo_game.network.ConnectionStatus
import com.game.xo_game.ui.components.PrimaryButton
import com.game.xo_game.ui.local.OptionGroup
import com.game.xo_game.ui.theme.XoTheme

internal val SeriesLength.label: String
    get() = when (this) {
        SeriesLength.SINGLE_GAME -> tr("1 game")
        SeriesLength.BEST_OF_THREE -> tr("Best of 3")
        SeriesLength.BEST_OF_FIVE -> tr("Best of 5")
    }

internal val MoveTimeLimit.label: String get() = seconds?.let { tr("{0} s", it) } ?: tr("Off")

internal val HostMark.label: String
    get() = when (this) {
        HostMark.X -> "X"
        HostMark.O -> "O"
        HostMark.RANDOM -> tr("Random")
    }

@Composable
internal fun CreateRoomScreen(
    profile: PlayerProfile,
    connection: ConnectionStatus,
    pending: Boolean,
    failed: Boolean,
    onCreate: (RoomSettings) -> Unit,
    onBack: () -> Unit,
) {
    var length by rememberSaveable { mutableStateOf(SeriesLength.SINGLE_GAME) }
    var mark by rememberSaveable { mutableStateOf(HostMark.X) }
    var timer by rememberSaveable { mutableStateOf(MoveTimeLimit.ONLINE_DEFAULT) }
    OnlinePage(
        profile = profile,
        title = tr("Create room"),
        onBack = onBack,
        bottom = {
            ConnectionLine(connection)
            if (failed) {
                Text(
                    text = tr("Couldn't create the room. Try again."),
                    style = MaterialTheme.typography.labelMedium,
                    color = XoTheme.colors.danger,
                )
            }
            PrimaryButton(
                text = if (pending) tr("Creating…") else tr("Create room"),
                onClick = { onCreate(RoomSettings(length, mark, timer)) },
                enabled = connection == ConnectionStatus.CONNECTED && !pending,
                height = 58.dp,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) { _ ->
        Text(
            text = tr("Set the rules, then share the code with a friend. Only people with the code can join."),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
            color = XoTheme.colors.textSecondary,
        )
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            RuleGroup(tr("First to win the majority takes the match.")) {
                OptionGroup(tr("Match length"), SeriesLength.entries, length, { it.label }, { length = it }, wide = false)
            }
            RuleGroup(tr("Your friend gets the other piece. X always moves first.")) {
                OptionGroup(tr("You play"), HostMark.entries, mark, { it.label }, { mark = it }, wide = false)
            }
            RuleGroup(tr("Time runs out: a random move is played. Twice in a row: you lose.")) {
                OptionGroup(tr("Time per move"), MoveTimeLimit.ROOM_OPTIONS, timer, { it.label }, { timer = it }, wide = false)
            }
        }
    }
}

@Composable
private fun RuleGroup(hint: String, options: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        options()
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = XoTheme.colors.textSecondary,
        )
    }
}
