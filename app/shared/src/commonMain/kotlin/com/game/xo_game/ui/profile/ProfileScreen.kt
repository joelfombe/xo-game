package com.game.xo_game.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.core.protocol.MatchOutcome
import com.game.xo_game.core.protocol.PlayerStats
import com.game.xo_game.i18n.tr
import com.game.xo_game.network.ConnectionStatus
import com.game.xo_game.ui.components.Avatar
import com.game.xo_game.ui.home.SidebarItem
import com.game.xo_game.ui.online.ConnectionLine
import com.game.xo_game.ui.online.OnlinePage
import com.game.xo_game.ui.theme.XoShapes
import com.game.xo_game.ui.theme.XoTheme

data class HistoryRow(
    val title: String,
    val detail: String,
    val avatar: Int?,
    val outcome: MatchOutcome,
)

data class ProfileUiState(
    val profile: PlayerProfile,
    val stats: PlayerStats?,
    val connection: ConnectionStatus,
    val history: List<HistoryRow>,
)

@Composable
fun ProfileScreen(state: ProfileUiState, onBack: () -> Unit) {
    OnlinePage(profile = state.profile, title = tr("Profile"), onBack = onBack, sidebarItem = SidebarItem.Profile) { wide ->
        IdentityCard(state.profile)
        val stats = state.stats
        if (stats == null) {
            Panel {
                Text(
                    text = tr("Online stats"),
                    style = MaterialTheme.typography.titleMedium,
                    color = XoTheme.colors.text,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = tr("Quick matches and private rooms count here. Connect to the server to see them."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = XoTheme.colors.textSecondary,
                )
                ConnectionLine(state.connection)
            }
        } else {
            StatTiles(stats, wide)
            ResultsCard(stats)
        }
        HistoryPanel(state.history)
    }
}

@Composable
private fun IdentityCard(profile: PlayerProfile) {
    val colors = XoTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(colors.surface).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Avatar(color = colors.avatars[profile.avatar.mod(colors.avatars.size)], size = 64.dp)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(profile.name, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp), color = colors.text)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Badge(tr("Guest"), colors.guestBadge, colors.onGuestBadge)
                Badge(tr("Unrated"), colors.track, colors.textSecondary)
            }
        }
    }
}

@Composable
private fun Badge(text: String, background: Color, ink: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = ink,
        modifier = Modifier.background(background, XoShapes.Pill).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
private fun StatTiles(stats: PlayerStats, wide: Boolean) {
    val colors = XoTheme.colors
    val tiles = if (wide) {
        listOf(
            Triple(tr("Games"), stats.games.toString(), colors.text),
            Triple(tr("Win rate"), "${stats.winRate}%", colors.markX),
            Triple(tr("Best streak"), stats.bestStreak.toString(), colors.text),
            Triple(tr("Current streak"), stats.currentStreak.toString(), colors.text),
        )
    } else {
        listOf(
            Triple(tr("Games"), stats.games.toString(), colors.text),
            Triple(tr("Wins"), stats.wins.toString(), colors.markX),
            Triple(tr("Draws"), stats.draws.toString(), colors.textSecondary),
            Triple(tr("Losses"), stats.losses.toString(), colors.danger),
        )
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.forEach { (label, value, color) ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surface)
                    .padding(vertical = 14.dp, horizontal = 8.dp)
                    .clearAndSetSemantics { contentDescription = "$label $value" },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp), color = color)
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ResultsCard(stats: PlayerStats) {
    val colors = XoTheme.colors
    Panel {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = tr("Win rate {0}%", stats.winRate),
                style = MaterialTheme.typography.titleMedium,
                color = colors.text,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = tr("Best streak {0} · Current {1}", stats.bestStreak, stats.currentStreak),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp),
                color = colors.textSecondary,
            )
        }
        val description = listOf(
            Triple(stats.wins, "{0} win", "{0} wins"),
            Triple(stats.draws, "{0} draw", "{0} draws"),
            Triple(stats.losses, "{0} loss", "{0} losses"),
        ).joinToString { (count, one, many) -> tr(if (count == 1) one else many, count) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(XoShapes.Pill)
                .background(colors.track)
                .clearAndSetSemantics { contentDescription = description },
        ) {
            if (stats.games > 0) {
                listOf(stats.wins to colors.markX, stats.draws to colors.textSecondary, stats.losses to colors.danger)
                    .filter { it.first > 0 }
                    .forEach { (count, color) ->
                        Box(Modifier.weight(count.toFloat()).fillMaxHeight().background(color))
                    }
            }
        }
        Text(description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
    }
}

@Composable
private fun HistoryPanel(history: List<HistoryRow>) {
    val colors = XoTheme.colors
    Panel {
        Text(
            text = tr("Match history"),
            style = MaterialTheme.typography.titleMedium,
            color = colors.text,
            modifier = Modifier.semantics { heading() },
        )
        if (history.isEmpty()) {
            Text(
                text = tr("No games yet. Online matches and games against the bot show up here."),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }
        history.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (row.avatar != null) {
                    Avatar(color = colors.avatars[row.avatar.mod(colors.avatars.size)], size = 38.dp)
                } else {
                    Avatar(color = colors.tealInk, size = 38.dp)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = row.title,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 15.sp),
                        color = colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = row.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutcomeBadge(row.outcome)
            }
        }
    }
}

@Composable
private fun OutcomeBadge(outcome: MatchOutcome) {
    val colors = XoTheme.colors
    val (text, background, ink) = when (outcome) {
        MatchOutcome.WIN -> Triple(tr("Win"), colors.successContainer, colors.success)
        MatchOutcome.DRAW -> Triple(tr("Draw"), colors.track, colors.textSecondary)
        MatchOutcome.LOSS -> Triple(tr("Loss"), colors.dangerContainer, colors.danger)
    }
    Spacer(Modifier.width(4.dp))
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
        color = ink,
        modifier = Modifier.background(background, XoShapes.Pill).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun Panel(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(XoTheme.colors.surface).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        content()
    }
}
