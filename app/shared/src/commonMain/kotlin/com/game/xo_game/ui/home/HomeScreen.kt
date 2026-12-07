package com.game.xo_game.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.i18n.tr
import com.game.xo_game.ui.WideLayoutMinWidth
import com.game.xo_game.ui.components.Avatar
import com.game.xo_game.ui.components.MarkGlyph
import com.game.xo_game.ui.components.PrimaryButton
import com.game.xo_game.ui.components.SquareIconButton
import com.game.xo_game.ui.components.XoIcons
import com.game.xo_game.ui.theme.XoShapes
import com.game.xo_game.ui.theme.XoTheme

data class HomeActions(
    val onBot: () -> Unit,
    val onLocal: () -> Unit,
    val onSettings: () -> Unit,
    val onCreateRoom: () -> Unit,
    val onJoinRoom: () -> Unit,
    val onQuickMatch: () -> Unit,
)

private data class GameMode(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val ink: Color,
    val onClick: (() -> Unit)?,
)

private val WideContentMaxWidth = 1040.dp
private val ModeCardMinWidth = 200.dp
private val ModeGridGap = 16.dp

@Composable
fun HomeScreen(profile: PlayerProfile, actions: HomeActions) {
    val modes = gameModes(actions)
    BoxWithConstraints(Modifier.fillMaxSize().background(XoTheme.colors.background)) {
        if (maxWidth >= WideLayoutMinWidth) {
            WideHome(profile, modes, actions.onSettings, actions.onQuickMatch)
        } else {
            CompactHome(profile, modes, actions.onSettings, actions.onQuickMatch)
        }
    }
}

@Composable
private fun gameModes(actions: HomeActions): List<GameMode> {
    val colors = XoTheme.colors
    return listOf(
        GameMode(tr("vs Bot"), tr("Easy · Medium · Impossible"), XoIcons.Bot, colors.tealContainer, colors.tealInk, actions.onBot),
        GameMode(tr("Local"), tr("2 players"), XoIcons.TwoPlayers, colors.amberContainer, colors.amberInk, actions.onLocal),
        GameMode(tr("Create room"), tr("Invite with a code"), XoIcons.Plus, colors.blueContainer, colors.markX, actions.onCreateRoom),
        GameMode(tr("Join room"), tr("Enter a 6-character code"), XoIcons.Enter, colors.dangerContainer, colors.danger, actions.onJoinRoom),
    )
}

@Composable
private fun CompactHome(profile: PlayerProfile, modes: List<GameMode>, onSettings: () -> Unit, onQuickMatch: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        PlayerHeader(profile, onSettings)
        QuickMatchHero(
            onPlay = onQuickMatch,
            titleStyle = MaterialTheme.typography.headlineLarge,
            body = tr("Face a random player on Android or web."),
            bodyStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
            bodyMaxWidth = 220.dp,
            padding = 20.dp,
            shape = XoShapes.CardLarge,
            buttonHeight = 50.dp,
            decorationScale = 1f,
        )
        ModeGrid(modes, columns = 2, gap = 12.dp, wide = false)
    }
}

@Composable
private fun WideHome(profile: PlayerProfile, modes: List<GameMode>, onSettings: () -> Unit, onQuickMatch: () -> Unit) {
    Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Sidebar(profile, SidebarItem.Play, onSettings = onSettings)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            WideHomeContent(profile, modes, onQuickMatch)
        }
    }
}

@Composable
private fun WideHomeContent(profile: PlayerProfile, modes: List<GameMode>, onQuickMatch: () -> Unit) {
    val colors = XoTheme.colors
    Column(
        modifier = Modifier
            .widthIn(max = WideContentMaxWidth)
            .fillMaxWidth()
            .padding(horizontal = 40.dp, vertical = 36.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = tr("Hey, {0}! Ready for a round?", profile.shortName),
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp),
                color = colors.text,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = tr("Pick a mode. Every online match is cross-platform."),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = MaterialTheme.typography.bodyMedium.fontWeight),
                color = colors.textSecondary,
            )
        }
        QuickMatchHero(
            onPlay = onQuickMatch,
            titleStyle = MaterialTheme.typography.displayMedium.copy(fontSize = 42.sp),
            body = tr("We'll find you an opponent in seconds — on Android or the web."),
            bodyStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp),
            bodyMaxWidth = 380.dp,
            padding = 34.dp,
            shape = RoundedCornerShape(28.dp),
            buttonHeight = 56.dp,
            decorationScale = 1.7f,
        )
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = ((maxWidth + ModeGridGap) / (ModeCardMinWidth + ModeGridGap)).toInt().coerceIn(2, 4)
            ModeGrid(modes, columns = columns, gap = ModeGridGap, wide = true)
        }
    }
}

@Composable
private fun PlayerHeader(profile: PlayerProfile, onSettings: () -> Unit) {
    val colors = XoTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val openProfile = LocalOpenProfile.current
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .then(
                    if (openProfile != null) Modifier.clickable(role = Role.Button, onClickLabel = tr("Open profile"), onClick = openProfile) else Modifier,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Avatar(color = colors.avatars[profile.avatar], size = 48.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                    color = colors.text,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = tr("Guest · Unrated"),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onGuestBadge,
                    modifier = Modifier
                        .background(colors.guestBadge, XoShapes.Pill)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
        SquareIconButton(icon = XoIcons.Settings, contentDescription = tr("Settings"), onClick = onSettings)
    }
}

@Composable
private fun QuickMatchHero(
    onPlay: () -> Unit,
    titleStyle: TextStyle,
    body: String,
    bodyStyle: TextStyle,
    bodyMaxWidth: Dp,
    padding: Dp,
    shape: RoundedCornerShape,
    buttonHeight: Dp,
    decorationScale: Float,
) {
    val colors = XoTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.markX)
            .clipToBounds(),
    ) {
        HeroDecorations(decorationScale)
        Column(
            modifier = Modifier.padding(horizontal = padding, vertical = padding + 2.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = tr("ONLINE"),
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp, letterSpacing = 0.8.sp),
                color = colors.onMarkX.copy(alpha = 0.9f),
            )
            Text(
                text = tr("Quick match"),
                style = titleStyle,
                color = colors.onMarkX,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = body,
                style = bodyStyle,
                color = colors.onMarkX,
                modifier = Modifier.widthIn(max = bodyMaxWidth),
            )
            Row(
                modifier = Modifier.padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PrimaryButton(
                    text = tr("Play now"),
                    onClick = onPlay,
                    height = buttonHeight,
                    textStyle = MaterialTheme.typography.titleLarge.copy(fontSize = if (buttonHeight > 52.dp) 21.sp else 19.sp),
                )
            }
        }
    }
}

@Composable
private fun BoxScope.HeroDecorations(scale: Float) {
    val white = XoTheme.colors.onMarkX
    MarkGlyph(
        mark = Mark.O,
        strokeWidth = 7f,
        color = white,
        modifier = Modifier
            .align(Alignment.TopEnd)
            .offset(x = 28.dp * scale, y = (-26).dp * scale)
            .size(150.dp * scale)
            .alpha(0.18f),
    )
    MarkGlyph(
        mark = Mark.X,
        strokeWidth = 7f,
        color = white,
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .offset(x = (-60).dp * scale, y = 22.dp * scale)
            .size(80.dp * scale)
            .alpha(0.14f),
    )
}

@Composable
private fun ModeGrid(modes: List<GameMode>, columns: Int, gap: Dp, wide: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        modes.chunked(columns).forEach { row ->
            Row(
                modifier = Modifier.height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                row.forEach { ModeCard(it, wide, Modifier.weight(1f).fillMaxHeight()) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ModeCard(mode: GameMode, wide: Boolean, modifier: Modifier) {
    val colors = XoTheme.colors
    val shape = RoundedCornerShape(if (wide) 22.dp else 20.dp)
    val enabled = mode.onClick != null
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.surface)
            .border(2.dp, colors.borderSoft, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = { mode.onClick?.invoke() })
            .alpha(if (enabled) 1f else 0.5f)
            .padding(if (wide) 20.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(if (wide) 14.dp else 10.dp),
    ) {
        val tileSize = if (wide) 48.dp else 42.dp
        Box(
            modifier = Modifier
                .size(tileSize)
                .background(mode.tint, RoundedCornerShape(if (wide) 14.dp else 12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = mode.icon,
                contentDescription = null,
                tint = mode.ink,
                modifier = Modifier.size(if (wide) 26.dp else 24.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(if (wide) 4.dp else 2.dp)) {
            Text(
                text = mode.title,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = if (wide) 20.sp else 17.sp),
                color = colors.text,
            )
            Text(
                text = if (enabled) mode.subtitle else tr("Coming soon"),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = MaterialTheme.typography.bodyMedium.fontWeight),
                color = colors.textSecondary,
            )
        }
    }
}
