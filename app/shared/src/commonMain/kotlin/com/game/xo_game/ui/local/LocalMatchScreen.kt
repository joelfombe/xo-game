package com.game.xo_game.ui.local

import com.game.xo_game.i18n.tr
import com.game.xo_game.ui.feedback.LocalUserSettings
import com.game.xo_game.ui.ShortScreenBoardSize
import com.game.xo_game.ui.ShortScreenMaxHeight
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.game.xo_game.core.series.GameEndReason
import com.game.xo_game.core.series.Seat
import com.game.xo_game.local.LocalMatchUiState
import com.game.xo_game.ui.WideLayoutMinWidth
import com.game.xo_game.ui.components.ConfirmDialog
import com.game.xo_game.ui.components.GameBoard
import com.game.xo_game.ui.components.LinkButton
import com.game.xo_game.ui.components.ModalOverlay
import com.game.xo_game.ui.components.OverlayStyle
import com.game.xo_game.ui.components.ResultPeekBar
import com.game.xo_game.ui.components.PlayerStrip
import com.game.xo_game.ui.components.SecondaryButton
import com.game.xo_game.ui.components.SecondaryVariant
import com.game.xo_game.ui.components.SquareIconButton
import com.game.xo_game.ui.components.TimeBar
import com.game.xo_game.ui.components.markColor
import com.game.xo_game.ui.components.XoIcons
import com.game.xo_game.ui.match.AsidePanel
import com.game.xo_game.ui.match.MoveRow
import com.game.xo_game.ui.match.TallyItem
import com.game.xo_game.ui.match.WideTopBar
import com.game.xo_game.ui.match.cellForKey
import com.game.xo_game.ui.match.markTextColor
import com.game.xo_game.ui.theme.XoShapes
import com.game.xo_game.ui.theme.XoTheme
import kotlinx.coroutines.delay
import com.game.xo_game.feedback.GameCue
import com.game.xo_game.ui.feedback.GameFeedback
import kotlinx.coroutines.flow.Flow

data class LocalMatchActions(
    val onCell: (Int) -> Unit,
    val onUndo: () -> Unit,
    val onRestart: () -> Unit,
    val onPlayAgain: () -> Unit,
    val onChangePlayers: () -> Unit,
    val onHome: () -> Unit,
)

private const val LineRevealMillis = 900L
private const val OtherRevealMillis = 250L
private val AsideWidth = 360.dp
private val MaxBoardWidth = 520.dp
private val MinBoardWidth = 280.dp

@Composable
fun LocalMatchScreen(
    state: LocalMatchUiState,
    cues: Flow<GameCue>,
    actions: LocalMatchActions,
) {
    GameFeedback(cues)
    var confirmQuit by rememberSaveable { mutableStateOf(false) }
    var resultVisible by remember { mutableStateOf(false) }
    val lineWin = state.lastGame?.reason == GameEndReason.LINE
    LaunchedEffect(state.matchOver) {
        if (!state.matchOver) {
            resultVisible = false
        } else {
            confirmQuit = false
            delay(if (lineWin) LineRevealMillis else OtherRevealMillis)
            resultVisible = true
        }
    }
    val started = state.moves.isNotEmpty() || state.gameNumber > 1
    val requestQuit = { if (state.matchOver || !started) actions.onHome() else confirmQuit = true }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        onBackCompleted = requestQuit,
    )

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(XoTheme.colors.background)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event -> !confirmQuit && handleKey(event, state, actions) },
    ) {
        val wide = maxWidth >= WideLayoutMinWidth
        val showResult = resultVisible && state.matchOver
        var collapsed by rememberSaveable(state.matchOver) { mutableStateOf(false) }
        when {
            wide -> WideLocalLayout(state, actions, onQuit = requestQuit)
            showResult && collapsed -> Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.navigationBars)) {
                    CompactLocalLayout(state, actions, onQuit = requestQuit)
                }
                ResultPeekBar(
                    title = state.resultTitle(),
                    titleColor = state.matchWinner?.let { markTextColor(state.player(it).mark) } ?: XoTheme.colors.text,
                    onExpand = { collapsed = false },
                )
            }
            else -> CompactLocalLayout(state, actions, onQuit = requestQuit)
        }
        ModalOverlay(
            visible = showResult && (wide || !collapsed),
            style = if (wide) OverlayStyle.CenteredDialog else OverlayStyle.BottomSheet,
            scrimAlpha = 0.3f,
            onDismiss = if (wide) null else ({ collapsed = true }),
            dismissLabel = tr("Hide result"),
        ) {
            if (wide) {
                Box(Modifier.padding(24.dp)) {
                    LocalResultPanel(
                        state = state,
                        wide = true,
                        actions = actions,
                        modifier = Modifier
                            .widthIn(max = 480.dp)
                            .fillMaxWidth()
                            .background(XoTheme.colors.surface, XoShapes.Dialog)
                            .padding(start = 32.dp, end = 32.dp, top = 36.dp, bottom = 28.dp)
                            .verticalScroll(rememberScrollState()),
                    )
                }
            } else {
                LocalResultPanel(
                    state = state,
                    wide = false,
                    actions = actions,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(XoTheme.colors.surface, XoShapes.Sheet)
                        .verticalScroll(rememberScrollState())
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(PaddingValues(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 26.dp)),
                )
            }
        }
    }

    if (confirmQuit) {
        ConfirmDialog(
            title = tr("Quit match?"),
            message = tr("The score of this match will be lost."),
            confirmText = tr("Quit"),
            dismissText = tr("Keep playing"),
            onConfirm = {
                confirmQuit = false
                actions.onHome()
            },
            onDismiss = { confirmQuit = false },
        )
    }
}

private fun handleKey(event: KeyEvent, state: LocalMatchUiState, actions: LocalMatchActions): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    if (event.key == Key.Z && (event.isCtrlPressed || event.isMetaPressed)) {
        if (state.canUndo) actions.onUndo()
        return true
    }
    if (state.turn == null) return false
    val cell = event.key.digit()?.let(::cellForKey) ?: return false
    if (state.cells[cell] == null) actions.onCell(cell)
    return true
}

private fun Key.digit(): Int? = when (this) {
    Key.One, Key.NumPad1 -> 1
    Key.Two, Key.NumPad2 -> 2
    Key.Three, Key.NumPad3 -> 3
    Key.Four, Key.NumPad4 -> 4
    Key.Five, Key.NumPad5 -> 5
    Key.Six, Key.NumPad6 -> 6
    Key.Seven, Key.NumPad7 -> 7
    Key.Eight, Key.NumPad8 -> 8
    Key.Nine, Key.NumPad9 -> 9
    else -> null
}


@Composable
private fun LocalStrip(state: LocalMatchUiState, seat: Seat, compact: Boolean, modifier: Modifier = Modifier) {
    val player = state.player(seat)
    PlayerStrip(
        name = player.name,
        detail = state.statusOf(seat, compact),
        avatar = player.avatar,
        mark = player.mark,
        active = state.turn == seat,
        dimmed = state.turn == seat.other,
        horizontalPadding = if (compact) 14.dp else 16.dp,
        modifier = modifier,
    )
}

@Composable
private fun CompactLocalLayout(
    state: LocalMatchUiState,
    actions: LocalMatchActions,
    onQuit: () -> Unit,
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val colors = XoTheme.colors
    val short = maxHeight < ShortScreenMaxHeight
    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (short) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SquareIconButton(icon = XoIcons.Close, contentDescription = tr("Quit match"), onClick = onQuit, iconSize = 18.dp)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { ScorePill(state) }
            SquareIconButton(
                icon = XoIcons.Undo,
                contentDescription = tr("Undo last move"),
                onClick = actions.onUndo,
                enabled = state.canUndo,
            )
        }
        LocalStrip(
            state = state,
            seat = Seat.SECOND,
            compact = true,
            modifier = if (state.tabletop) Modifier.rotate(180f) else Modifier,
        )
        Column(
            modifier = if (short) Modifier.fillMaxWidth() else Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BoxWithConstraints(
                modifier = (if (short) Modifier else Modifier.weight(1f, fill = false)).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val side = if (short) ShortScreenBoardSize else if (maxWidth < maxHeight) maxWidth else maxHeight
                GameBoard(
                    cells = state.cells,
                    onCellClick = actions.onCell.takeIf { state.turn != null },
                    highlightedCells = state.winningCells,
                    hintCells = if (LocalUserSettings.current.hints) state.hintCells else emptySet(),
                    modifier = Modifier.size(side),
                )
            }
            TurnText(state, large = false)
            MoveTimeBar(state)
            LinkButton(
                text = tr("Restart game"),
                onClick = actions.onRestart,
                enabled = state.canRestart,
                color = colors.markX,
            )
        }
        LocalStrip(state = state, seat = Seat.FIRST, compact = true)
    }
}

@Composable
private fun ScorePill(state: LocalMatchUiState) {
    val colors = XoTheme.colors
    val description = "${state.length.label}, ${state.gameProgress()}. " +
        "${state.player1.name} ${state.player1.wins}, ${state.player2.name} ${state.player2.wins}"
    Row(
        modifier = Modifier
            .background(colors.surface, XoShapes.Pill)
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScoreNumber(state.player1.wins, markTextColor(state.player1.mark))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = state.length.label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = colors.textSecondary,
            )
            Text(
                text = if (state.matchOver) tr("Final") else tr("Game {0}", state.gameNumber),
                style = MaterialTheme.typography.labelSmall,
                color = colors.text,
            )
        }
        ScoreNumber(state.player2.wins, markTextColor(state.player2.mark))
    }
}

@Composable
private fun ScoreNumber(value: Int, color: Color) {
    Text(text = value.toString(), style = MaterialTheme.typography.headlineSmall, color = color)
}

@Composable
private fun TurnText(state: LocalMatchUiState, large: Boolean, modifier: Modifier = Modifier) {
    Text(
        text = state.turnText(),
        style = if (large) MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp) else MaterialTheme.typography.headlineSmall,
        color = state.turnColor(),
        textAlign = if (large) TextAlign.Start else TextAlign.Center,
        modifier = modifier
            .heightIn(min = if (large) 32.dp else 27.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun MoveTimeBar(state: LocalMatchUiState) {
    val seconds = state.secondsLeft
    val total = state.timeLimit.seconds
    val turn = state.turn
    if (seconds != null && total != null && turn != null) {
        TimeBar(secondsLeft = seconds, totalSeconds = total, color = markColor(state.player(turn).mark))
    }
}

@Composable
private fun WideLocalLayout(state: LocalMatchUiState, actions: LocalMatchActions, onQuit: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        WideTopBar(title = tr("Local match"), subtitle = state.rulesSummary(), leaveText = tr("Quit"), onLeave = onQuit)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val byWidth = maxWidth - AsideWidth - 32.dp - 48.dp
            val byHeight = maxHeight - 64.dp - (62.dp * 2 + 14.dp * 2)
            val boardSize = minOf(MaxBoardWidth, byWidth, byHeight).coerceAtLeast(MinBoardWidth)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally),
            ) {
                Column(Modifier.width(boardSize), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    LocalStrip(state, Seat.SECOND, compact = false)
                    GameBoard(
                        cells = state.cells,
                        onCellClick = actions.onCell.takeIf { state.turn != null },
                        highlightedCells = state.winningCells,
                        hintCells = if (LocalUserSettings.current.hints) state.hintCells else emptySet(),
                        spacing = 10.dp,
                        cornerRadius = 30.dp,
                        cellCornerRadius = 22.dp,
                        showCellKeys = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LocalStrip(state, Seat.FIRST, compact = false)
                }
                WideAside(state, actions)
            }
        }
    }
}

@Composable
private fun WideAside(state: LocalMatchUiState, actions: LocalMatchActions) {
    val colors = XoTheme.colors
    Column(Modifier.width(AsideWidth), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AsidePanel {
            TurnText(state, large = true, modifier = Modifier.fillMaxWidth())
            MoveTimeBar(state)
            ScoreRow(state, fill = true)
            Text(
                text = state.gameProgress().let { if (state.matchOver) it else tr("{0} · keys 1 to 9 play a cell, Ctrl+Z undoes.", it) },
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = MaterialTheme.typography.bodyMedium.fontWeight),
                color = colors.textSecondary,
            )
        }
        AsidePanel {
            Text(
                text = tr("Moves"),
                style = MaterialTheme.typography.titleMedium,
                color = colors.text,
                modifier = Modifier.semantics { heading() },
            )
            if (state.moves.isEmpty()) {
                Text(text = tr("No moves yet."), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            }
            state.moves.forEach { MoveRow(it.number, it.mark, state.player(it.seat).name, it.cell) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton(
                text = tr("Undo"),
                onClick = actions.onUndo,
                enabled = state.canUndo,
                height = 48.dp,
                variant = SecondaryVariant.Neutral,
                textStyle = MaterialTheme.typography.labelLarge,
                leadingIcon = XoIcons.Undo,
                modifier = Modifier.weight(1f),
            )
            SecondaryButton(
                text = tr("Restart game"),
                onClick = actions.onRestart,
                enabled = state.canRestart,
                height = 48.dp,
                variant = SecondaryVariant.Neutral,
                textStyle = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun ScoreRow(state: LocalMatchUiState, fill: Boolean) {
    val colors = XoTheme.colors
    val description = tr(
        "Score: {0} {1}, draws {2}, {3} {4}",
        state.player1.name,
        state.player1.wins,
        state.draws,
        state.player2.name,
        state.player2.wins,
    )
    Row(
        modifier = Modifier
            .then(if (fill) Modifier.fillMaxWidth() else Modifier)
            .background(colors.background, RoundedCornerShape(if (fill) 16.dp else 18.dp))
            .padding(horizontal = 20.dp, vertical = if (fill) 10.dp else 12.dp)
            .clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = if (fill) Arrangement.SpaceAround else Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TallyItem(state.player1.wins, state.player1.name, markTextColor(state.player1.mark), wide = false)
        TallyItem(state.draws, tr("Draws"), colors.textSecondary, wide = false)
        TallyItem(state.player2.wins, state.player2.name, markTextColor(state.player2.mark), wide = false)
    }
}
