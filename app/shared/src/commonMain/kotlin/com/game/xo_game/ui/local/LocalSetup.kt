package com.game.xo_game.ui.local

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.series.MoveTimeLimit
import com.game.xo_game.core.series.SeriesLength
import com.game.xo_game.local.LocalMatchConfig
import com.game.xo_game.local.LocalPlayers
import com.game.xo_game.ui.WideLayoutMinWidth
import com.game.xo_game.ui.components.Avatar
import com.game.xo_game.ui.components.MarkGlyph
import com.game.xo_game.ui.components.ModalOverlay
import com.game.xo_game.ui.components.OverlayStyle
import com.game.xo_game.ui.components.PrimaryButton
import com.game.xo_game.ui.components.SquareIconButton
import com.game.xo_game.ui.components.XoIcons
import com.game.xo_game.ui.components.XoTextField
import com.game.xo_game.ui.theme.XoShapes
import com.game.xo_game.ui.theme.XoTheme

private const val Title = "Local match"

private class LocalSetupForm(
    val player1: String,
    val player2: String,
    val player1PlaysX: Boolean,
    val length: SeriesLength,
    val timeLimit: MoveTimeLimit,
    val tabletop: Boolean,
    val onPlayer1: (String) -> Unit,
    val onPlayer2: (String) -> Unit,
    val onSwap: () -> Unit,
    val onLength: (SeriesLength) -> Unit,
    val onTimeLimit: (MoveTimeLimit) -> Unit,
    val onTabletop: (Boolean) -> Unit,
    val onStart: () -> Unit,
    val onClose: () -> Unit,
)

@Composable
fun LocalSetupOverlay(
    visible: Boolean,
    defaultPlayer1: String,
    onDismiss: () -> Unit,
    onStart: (LocalMatchConfig) -> Unit,
) {
    var player1 by rememberSaveable { mutableStateOf(LocalPlayers.limit(defaultPlayer1)) }
    var player2 by rememberSaveable { mutableStateOf("") }
    var player1PlaysX by rememberSaveable { mutableStateOf(true) }
    var length by rememberSaveable { mutableStateOf(SeriesLength.SINGLE_GAME) }
    var timeLimit by rememberSaveable { mutableStateOf(MoveTimeLimit.LOCAL_DEFAULT) }
    var tabletop by rememberSaveable { mutableStateOf(false) }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = visible,
        onBackCompleted = onDismiss,
    )
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= WideLayoutMinWidth
        val form = LocalSetupForm(
            player1 = player1,
            player2 = player2,
            player1PlaysX = player1PlaysX,
            length = length,
            timeLimit = timeLimit,
            tabletop = tabletop,
            onPlayer1 = { player1 = LocalPlayers.limit(it) },
            onPlayer2 = { player2 = LocalPlayers.limit(it) },
            onSwap = { player1PlaysX = !player1PlaysX },
            onLength = { length = it },
            onTimeLimit = { timeLimit = it },
            onTabletop = { tabletop = it },
            onStart = {
                onStart(
                    LocalMatchConfig(
                        player1 = LocalPlayers.resolve(player1, LocalPlayers.PLAYER_1),
                        player2 = LocalPlayers.resolve(player2, LocalPlayers.PLAYER_2),
                        player1PlaysX = player1PlaysX,
                        length = length,
                        timeLimit = timeLimit,
                        tabletop = tabletop && !wide,
                    ),
                )
            },
            onClose = onDismiss,
        )
        ModalOverlay(
            visible = visible,
            style = if (wide) OverlayStyle.CenteredDialog else OverlayStyle.FullScreen,
            scrimAlpha = if (wide) 0.4f else 0f,
            onDismiss = onDismiss,
        ) {
            if (wide) WideLocalSetup(form) else CompactLocalSetup(form)
        }
    }
}

@Composable
private fun CompactLocalSetup(form: LocalSetupForm) {
    val colors = XoTheme.colors
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 28.dp)
                .semantics { paneTitle = Title },
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SquareIconButton(icon = XoIcons.Back, contentDescription = "Back", onClick = form.onClose)
                Column {
                    Text(
                        text = Title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp),
                        color = colors.text,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = "2 players",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        color = colors.textSecondary,
                    )
                }
            }
            Box(contentAlignment = Alignment.Center) {
                Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
                    PlayerCard(form, first = true, wide = false)
                    PlayerCard(form, first = false, wide = false)
                }
                SwapButton(form.onSwap, compact = true)
            }
            OptionGroup(
                title = "Match",
                options = SeriesLength.entries,
                selected = form.length,
                label = { it.label },
                onSelect = form.onLength,
                wide = false,
            )
            OptionGroup(
                title = "Time",
                options = MoveTimeLimit.LOCAL_OPTIONS,
                selected = form.timeLimit,
                label = { it.label },
                onSelect = form.onTimeLimit,
                wide = false,
            )
            TabletopRow(form.tabletop, form.onTabletop)
            Spacer(Modifier.weight(1f))
            PrimaryButton(text = "Start", onClick = form.onStart, height = 58.dp, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun WideLocalSetup(form: LocalSetupForm) {
    val colors = XoTheme.colors
    Box(Modifier.padding(24.dp)) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .background(colors.surface, XoShapes.Dialog)
                .verticalScroll(rememberScrollState())
                .padding(32.dp)
                .semantics { paneTitle = Title },
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = Title,
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp),
                        color = colors.text,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = "2 players",
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                        color = colors.textSecondary,
                    )
                }
                SquareIconButton(icon = XoIcons.Close, contentDescription = "Close", onClick = form.onClose, iconSize = 18.dp)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PlayerCard(form, first = true, wide = true, modifier = Modifier.weight(1f))
                SwapButton(form.onSwap, compact = false)
                PlayerCard(form, first = false, wide = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OptionGroup(
                    title = "Match",
                    options = SeriesLength.entries,
                    selected = form.length,
                    label = { it.label },
                    onSelect = form.onLength,
                    wide = true,
                    modifier = Modifier.weight(1f),
                )
                OptionGroup(
                    title = "Time",
                    options = MoveTimeLimit.LOCAL_OPTIONS,
                    selected = form.timeLimit,
                    label = { it.label },
                    onSelect = form.onTimeLimit,
                    wide = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = LocalFootnote,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                PrimaryButton(text = "Start", onClick = form.onStart, modifier = Modifier.widthIn(min = 160.dp))
            }
        }
    }
}

@Composable
private fun PlayerCard(form: LocalSetupForm, first: Boolean, wide: Boolean, modifier: Modifier = Modifier) {
    val colors = XoTheme.colors
    val playsX = form.player1PlaysX == first
    val number = if (first) 1 else 2
    val label = "Player $number · " + if (playsX) "X" else "O"
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(if (wide) colors.background else colors.surface, RoundedCornerShape(if (wide) 22.dp else 20.dp))
            .padding(if (wide) 16.dp else 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
            maxLines = 1,
            modifier = Modifier.padding(start = AvatarSize + RowGap),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(RowGap)) {
            Avatar(color = colors.avatars[if (first) LocalPlayers.PLAYER_1_AVATAR else LocalPlayers.PLAYER_2_AVATAR], size = AvatarSize)
            XoTextField(
                value = if (first) form.player1 else form.player2,
                onValueChange = if (first) form.onPlayer1 else form.onPlayer2,
                label = "Player $number name",
                placeholder = if (first) LocalPlayers.PLAYER_1 else LocalPlayers.PLAYER_2,
                height = 44.dp,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp),
                imeAction = if (first) ImeAction.Next else ImeAction.Done,
                modifier = Modifier.weight(1f),
            )
            MarkGlyph(
                mark = if (playsX) Mark.X else Mark.O,
                strokeWidth = 7f,
                modifier = Modifier
                    .size(34.dp)
                    .semantics { contentDescription = if (playsX) "Plays X" else "Plays O" },
            )
        }
    }
}

private val AvatarSize = 48.dp
private val RowGap = 12.dp

@Composable
private fun SwapButton(onClick: () -> Unit, compact: Boolean) {
    val colors = XoTheme.colors
    Box(
        modifier = Modifier
            .size(48.dp)
            .then(if (compact) Modifier.background(colors.background, CircleShape).padding(4.dp) else Modifier)
            .clip(CircleShape)
            .background(colors.action)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Swap X and O" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = XoIcons.Swap,
            contentDescription = null,
            tint = colors.text,
            modifier = Modifier.size(22.dp).rotate(if (compact) 0f else 90f),
        )
    }
}

@Composable
private fun <T> OptionGroup(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    wide: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = XoTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = title, style = MaterialTheme.typography.labelMedium, color = colors.text)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (wide) colors.background else colors.surface, RoundedCornerShape(16.dp))
                .then(if (wide) Modifier else Modifier.border(2.dp, colors.borderSoft, RoundedCornerShape(16.dp)))
                .padding(4.dp)
                .selectableGroup()
                .semantics { contentDescription = title },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (wide) 42.dp else 40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) colors.markX else colors.background.copy(alpha = 0f))
                        .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(option) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label(option),
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                        color = if (isSelected) colors.surface else colors.text,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun TabletopRow(checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = XoTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = "Tabletop mode", style = MaterialTheme.typography.labelLarge, color = colors.text)
            Text(
                text = "Flips the top player's info so you can sit face to face.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = colors.textSecondary,
            )
        }
        SwitchTrack(checked)
    }
}

@Composable
private fun SwitchTrack(checked: Boolean, width: Dp = 52.dp) {
    val colors = XoTheme.colors
    Box(
        modifier = Modifier
            .size(width = width, height = 30.dp)
            .background(if (checked) colors.markX else colors.radioOutline, XoShapes.Pill),
    ) {
        Box(
            Modifier
                .offset(x = if (checked) width - 27.dp else 3.dp, y = 3.dp)
                .size(24.dp)
                .background(colors.surface, CircleShape),
        )
    }
}

internal val SeriesLength.label: String
    get() = when (this) {
        SeriesLength.SINGLE_GAME -> "1 game"
        SeriesLength.BEST_OF_THREE -> "Best of 3"
        SeriesLength.BEST_OF_FIVE -> "Best of 5"
    }

internal val MoveTimeLimit.label: String
    get() = seconds?.let { "$it s" } ?: "Off"

internal const val LocalFootnote = "Local games don't count toward your stats."
