package com.game.xo_game.ui.online

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.core.protocol.HostMark
import com.game.xo_game.core.protocol.PlayerInfo
import com.game.xo_game.core.protocol.RoomCode
import com.game.xo_game.core.protocol.RoomView
import com.game.xo_game.i18n.tr
import com.game.xo_game.network.ConnectionStatus
import com.game.xo_game.online.label
import com.game.xo_game.ui.components.Avatar
import com.game.xo_game.ui.components.LinkButton
import com.game.xo_game.ui.components.MarkGlyph
import com.game.xo_game.ui.components.PrimaryButton
import com.game.xo_game.ui.components.SecondaryButton
import com.game.xo_game.ui.components.SecondaryVariant
import com.game.xo_game.ui.components.XoIcons
import com.game.xo_game.ui.theme.XoTheme

internal class RoomActions(
    val onStart: () -> Unit,
    val onLeave: () -> Unit,
    val onCopy: () -> Unit,
    val onShare: () -> Unit,
)

@Composable
internal fun RoomScreen(
    profile: PlayerProfile,
    room: RoomView,
    youAreHost: Boolean,
    connection: ConnectionStatus,
    actions: RoomActions,
) {
    val colors = XoTheme.colors
    val full = room.guest != null
    OnlinePage(
        profile = profile,
        title = tr("Private room"),
        onBack = actions.onLeave,
        backLabel = tr("Leave room"),
        trailing = {
            Text(
                text = if (full) tr("2/2 players") else tr("1/2 players"),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp),
                color = colors.textSecondary,
                modifier = Modifier
                    .background(colors.track, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        },
        bottom = {
            ConnectionLine(connection)
            if (youAreHost) {
                PrimaryButton(
                    text = tr("Start match"),
                    onClick = actions.onStart,
                    enabled = full && connection == ConnectionStatus.CONNECTED,
                    height = 58.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .background(colors.blueContainer, RoundedCornerShape(16.dp)),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(XoIcons.Clock, contentDescription = null, tint = colors.markXShadow, modifier = Modifier.size(20.dp))
                    Text(
                        text = tr("Waiting for {0} to start…", room.host.name),
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 15.sp),
                        color = colors.markXShadow,
                    )
                }
                LinkButton(
                    text = tr("Leave room"),
                    onClick = actions.onLeave,
                    color = colors.danger,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
            Text(
                text = tr("The room closes after 10 minutes without a second player."),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) { wide ->
        CodeCard(room.code, actions, wide)
        RuleChips(room)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = tr("Players"),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                color = colors.text,
                modifier = Modifier.semantics { heading() },
            )
            val hostMark = when (room.settings.hostMark) {
                HostMark.X -> Mark.X
                HostMark.O -> Mark.O
                HostMark.RANDOM -> null
            }
            PlayerRow(room.host, youAreHost, tr("Host · {0}", tr(room.host.platform.label)), hostMark, ready = false)
            val guest = room.guest
            if (guest != null) {
                PlayerRow(guest, !youAreHost, tr("Ready · {0}", tr(guest.platform.label)), hostMark?.opponent, ready = true)
            } else {
                WaitingRow(hostMark?.opponent)
            }
        }
    }
}

@Composable
private fun CodeCard(code: String, actions: RoomActions, wide: Boolean) {
    val colors = XoTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(24.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = tr("Room code").uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp, letterSpacing = 0.8.sp),
            color = colors.textSecondary,
        )
        Text(
            text = RoomCode.format(code),
            style = MaterialTheme.typography.displayLarge.copy(fontSize = if (wide) 52.sp else 46.sp, letterSpacing = 6.sp),
            color = colors.markX,
            modifier = Modifier.semantics { contentDescription = tr("Room code {0}", code.toList().joinToString(" ")) },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton(
                text = tr("Copy code"),
                onClick = actions.onCopy,
                variant = SecondaryVariant.Neutral,
                height = 48.dp,
                leadingIcon = XoIcons.Copy,
                textStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                modifier = Modifier.weight(1f),
            )
            SecondaryButton(
                text = tr("Share invite"),
                onClick = actions.onShare,
                variant = SecondaryVariant.FilledBlue,
                height = 48.dp,
                leadingIcon = XoIcons.Share,
                textStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RuleChips(room: RoomView) {
    val colors = XoTheme.colors
    val timer = room.settings.timeLimit.seconds?.let { tr("{0} s per move", it) } ?: tr("No timer")
    val pieces = when (room.settings.hostMark) {
        HostMark.X -> tr("Host plays X")
        HostMark.O -> tr("Host plays O")
        HostMark.RANDOM -> tr("Random pieces")
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(room.settings.length.label, timer, pieces).forEach { chip ->
            Text(
                text = chip,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp),
                color = colors.text,
                modifier = Modifier
                    .background(colors.surface, CircleShape)
                    .border(2.dp, colors.borderSoft, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
private fun PlayerRow(player: PlayerInfo, isYou: Boolean, detail: String, mark: Mark?, ready: Boolean) {
    val colors = XoTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Avatar(colors.avatars[player.avatar % colors.avatars.size], size = 44.dp)
        Column(Modifier.weight(1f)) {
            Text(
                text = if (isYou) tr("{0} (you)", player.name) else player.name,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp),
                color = colors.text,
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = if (ready) colors.success else colors.textSecondary,
            )
        }
        if (mark != null) {
            MarkGlyph(
                mark,
                Modifier.size(28.dp).semantics {
                    contentDescription = tr("Plays {0}", mark.name)
                    role = Role.Image
                },
            )
        }
    }
}

@Composable
private fun WaitingRow(mark: Mark?) {
    val colors = XoTheme.colors
    val dash = colors.border
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawRoundRect(
                    color = dash,
                    cornerRadius = CornerRadius(18.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
                )
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(44.dp).background(colors.track, CircleShape), contentAlignment = Alignment.Center) {
            Icon(XoIcons.More, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = tr("Waiting for a player…"),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp),
                color = colors.textSecondary,
            )
            Text(
                text = mark?.let { tr("They'll play {0}", it.name) } ?: tr("Pieces are drawn at the start"),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = colors.textSecondary,
            )
        }
    }
}
