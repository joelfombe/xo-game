package com.game.xo_game.ui.online

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.protocol.PlayerInfo
import com.game.xo_game.i18n.tr
import com.game.xo_game.network.ConnectionStatus
import com.game.xo_game.online.label
import com.game.xo_game.ui.WideLayoutMinWidth
import com.game.xo_game.ui.components.Avatar
import com.game.xo_game.ui.components.MarkGlyph
import com.game.xo_game.ui.components.ModalOverlay
import com.game.xo_game.ui.components.OverlayStyle
import com.game.xo_game.ui.components.SecondaryButton
import com.game.xo_game.ui.components.SecondaryVariant
import com.game.xo_game.ui.components.XoIcons
import com.game.xo_game.ui.theme.XoTheme
import kotlinx.coroutines.delay

const val BOT_SUGGESTION_SECONDS = 20

@Composable
fun QuickMatchSearchOverlay(
    visible: Boolean,
    searchingSince: Long?,
    now: () -> Long,
    connection: ConnectionStatus,
    onCancel: () -> Unit,
    onPlayBot: () -> Unit,
) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = visible,
        onBackCompleted = onCancel,
    )
    var elapsed by remember { mutableLongStateOf(0L) }
    LaunchedEffect(searchingSince) {
        while (searchingSince != null) {
            elapsed = ((now() - searchingSince) / 1000).coerceAtLeast(0)
            delay(250)
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= WideLayoutMinWidth
        ModalOverlay(
            visible = visible,
            style = if (wide) OverlayStyle.CenteredDialog else OverlayStyle.FullScreen,
            scrimAlpha = 0.4f,
        ) {
            val search = SearchContent(elapsed, connection, onCancel, onPlayBot)
            if (wide) WideSearch(search) else CompactSearch(search)
        }
    }
}

private class SearchContent(
    val elapsedSeconds: Long,
    val connection: ConnectionStatus,
    val onCancel: () -> Unit,
    val onPlayBot: () -> Unit,
) {
    val showBot: Boolean get() = elapsedSeconds >= BOT_SUGGESTION_SECONDS
    val clock: String get() = "${elapsedSeconds / 60}:${(elapsedSeconds % 60).toString().padStart(2, '0')}"
}

@Composable
private fun CompactSearch(search: SearchContent) {
    val colors = XoTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.markX)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = tr("Quick match").uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp, letterSpacing = 0.8.sp),
            color = colors.onMarkX.copy(alpha = 0.9f),
        )
        Spacer(Modifier.height(48.dp))
        Radar(size = 220)
        Spacer(Modifier.height(32.dp))
        SearchHeadline(search, colors.onMarkX)
        Spacer(Modifier.weight(1f).height(24.dp))
        if (search.showBot) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(colors.surface)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BotSuggestion(search)
            }
            Spacer(Modifier.height(14.dp))
        }
        SecondaryButton(
            text = tr("Cancel"),
            onClick = search.onCancel,
            modifier = Modifier.fillMaxWidth(),
            variant = SecondaryVariant.FilledDark,
        )
    }
}

@Composable
private fun WideSearch(search: SearchContent) {
    val colors = XoTheme.colors
    Column(
        modifier = Modifier
            .padding(24.dp)
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(colors.surface),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().background(colors.markX).padding(horizontal = 28.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Radar(size = 160)
            Spacer(Modifier.height(16.dp))
            SearchHeadline(search, colors.onMarkX)
        }
        Column(
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (search.showBot) {
                BotSuggestion(search)
            }
            SecondaryButton(
                text = tr("Cancel"),
                onClick = search.onCancel,
                modifier = Modifier.fillMaxWidth(),
                variant = SecondaryVariant.Neutral,
            )
        }
    }
}

@Composable
private fun SearchHeadline(search: SearchContent, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = tr("Finding an opponent…"),
            style = MaterialTheme.typography.headlineLarge,
            color = color,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = search.clock,
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp),
            color = color,
            modifier = Modifier.semantics { contentDescription = tr("Searching for {0} seconds", search.elapsedSeconds) },
        )
        Text(
            text = when (search.connection) {
                ConnectionStatus.CONNECTED -> tr("Looking for players on Android and the web.")
                ConnectionStatus.UPDATE_REQUIRED -> tr("Update the app to play online.")
                ConnectionStatus.RECONNECTING -> tr("Can't reach the server. Trying again…")
                else -> tr("Connecting to the server…")
            },
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
            color = color,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 280.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun BotSuggestion(search: SearchContent) {
    val colors = XoTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(colors.tealContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(XoIcons.Bot, contentDescription = null, tint = colors.tealInk, modifier = Modifier.size(24.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(tr("Taking a while?"), style = MaterialTheme.typography.titleMedium, color = colors.text)
            Text(
                text = tr("Play the bot while you wait. We'll keep searching and pull you in when someone shows up."),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = colors.textSecondary,
            )
        }
    }
    SecondaryButton(
        text = tr("Play vs Bot meanwhile"),
        onClick = search.onPlayBot,
        modifier = Modifier.fillMaxWidth(),
        height = 48.dp,
    )
}

@Composable
private fun Radar(size: Int) {
    val colors = XoTheme.colors
    val ring = colors.onMarkX
    Box(Modifier.size(size.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().border(2.dp, ring.copy(alpha = 0.18f), CircleShape))
        Box(Modifier.fillMaxSize().padding((size / 8).dp).border(2.dp, ring.copy(alpha = 0.28f), CircleShape))
        Box(Modifier.fillMaxSize().padding((size / 4).dp).clip(CircleShape).background(ring.copy(alpha = 0.14f)))
        Box(
            modifier = Modifier.size((size * 0.37f).dp).clip(CircleShape).background(ring),
            contentAlignment = Alignment.Center,
        ) {
            MarkGlyph(Mark.X, color = colors.markX, modifier = Modifier.size((size * 0.17f).dp))
        }
        PlatformBubble(XoIcons.Phone, colors.action, Modifier.align(Alignment.TopEnd).offset(x = (-size / 7).dp, y = 6.dp))
        PlatformBubble(XoIcons.Desktop, ring, Modifier.align(Alignment.BottomStart).offset(x = (size / 13).dp, y = (-size / 16).dp))
    }
}

@Composable
private fun PlatformBubble(icon: androidx.compose.ui.graphics.vector.ImageVector, background: Color, modifier: Modifier) {
    Box(modifier.size(40.dp).clip(CircleShape).background(background), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = if (background == XoTheme.colors.action) XoTheme.colors.onAction else XoTheme.colors.text, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun MatchFoundScreen(you: PlayerInfo, opponent: PlayerInfo, youPlayX: Boolean, secondsLeft: Int, rematch: Boolean = false) {
    val colors = XoTheme.colors
    BoxWithConstraints(Modifier.fillMaxSize().background(colors.background)) {
        val wide = maxWidth >= WideLayoutMinWidth
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = if (wide) 48.dp else 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp, if (wide) Alignment.CenterVertically else Alignment.Top),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = tr("Quick match").uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp, letterSpacing = 0.8.sp),
                    color = colors.textSecondary,
                )
                Text(
                    text = if (rematch) tr("Rematch!") else tr("Match found!"),
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = if (wide) 40.sp else 36.sp),
                    color = colors.markX,
                    modifier = Modifier.semantics { heading() },
                )
            }
            val yourMark = if (youPlayX) Mark.X else Mark.O
            val theirMark = if (youPlayX) Mark.O else Mark.X
            if (wide) {
                Row(
                    modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    FoundCard(you, yourMark, isYou = true, modifier = Modifier.weight(1f))
                    VersusBadge()
                    FoundCard(opponent, theirMark, isYou = false, modifier = Modifier.weight(1f))
                }
            } else {
                Column(
                    modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    FoundCard(you, yourMark, isYou = true)
                    VersusBadge(Modifier.padding(vertical = 6.dp))
                    FoundCard(opponent, theirMark, isYou = false)
                }
            }
            Text(
                text = buildString {
                    append(if (youPlayX) tr("You go first") else tr("{0} goes first", opponent.name.substringBefore('#')))
                    append(" · ")
                    append(if (rematch) tr("sides swapped") else tr("coin toss"))
                },
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 15.sp),
                color = colors.markXShadow,
                modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(colors.blueContainer)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .size(if (wide) 96.dp else 120.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(6.dp, colors.markX, CircleShape)
                    .semantics { contentDescription = tr("Starting in {0} seconds", secondsLeft) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = secondsLeft.coerceAtLeast(1).toString(),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = if (wide) 48.sp else 60.sp),
                    color = colors.markX,
                )
            }
            Text(tr("Get ready…"), style = MaterialTheme.typography.labelMedium.copy(fontSize = 15.sp), color = colors.textSecondary)
        }
    }
}

@Composable
private fun FoundCard(player: PlayerInfo, mark: Mark, isYou: Boolean, modifier: Modifier = Modifier) {
    val colors = XoTheme.colors
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isYou) Modifier.border(3.dp, colors.markX, shape) else Modifier)
            .clip(shape)
            .background(colors.surface)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Avatar(color = colors.avatars[player.avatar.mod(colors.avatars.size)], size = 56.dp)
        Column(Modifier.weight(1f)) {
            Text(
                text = if (isYou) tr("{0} (you)", player.name) else player.name,
                style = MaterialTheme.typography.titleLarge,
                color = colors.text,
                maxLines = 1,
            )
            Text(
                text = tr("{0} · Guest", tr(player.platform.label)),
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                color = colors.textSecondary,
            )
        }
        Box(Modifier.semantics { contentDescription = tr("Plays {0}", mark.name) }) {
            MarkGlyph(mark, modifier = Modifier.size(44.dp))
        }
    }
}

@Composable
private fun VersusBadge(modifier: Modifier = Modifier) {
    val colors = XoTheme.colors
    Box(
        modifier = modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(colors.action)
            .border(5.dp, colors.background, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(tr("VS"), style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp), color = colors.onAction)
    }
}
