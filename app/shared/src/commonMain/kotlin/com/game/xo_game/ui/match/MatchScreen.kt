package com.game.xo_game.ui.match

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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.game.xo_game.match.MatchResult
import com.game.xo_game.match.MatchUiState
import com.game.xo_game.match.ResultReason
import com.game.xo_game.match.Turn
import com.game.xo_game.ui.components.ConfirmDialog
import com.game.xo_game.ui.components.GameBoard
import com.game.xo_game.ui.components.LinkButton
import com.game.xo_game.ui.components.ModalOverlay
import com.game.xo_game.ui.components.OverlayStyle
import com.game.xo_game.ui.components.ResultPeekBar
import com.game.xo_game.ui.components.PlayerStrip
import com.game.xo_game.ui.components.SquareIconButton
import com.game.xo_game.ui.components.TimeBar
import com.game.xo_game.ui.components.markColor
import com.game.xo_game.ui.components.XoIcons
import com.game.xo_game.ui.WideLayoutMinWidth
import com.game.xo_game.ui.theme.XoShapes
import com.game.xo_game.ui.theme.XoTheme
import kotlinx.coroutines.delay
import com.game.xo_game.feedback.GameCue
import com.game.xo_game.ui.feedback.GameFeedback
import kotlinx.coroutines.flow.Flow
import com.game.xo_game.core.protocol.Reaction

data class MatchActions(
    val onCell: (Int) -> Unit,
    val onResign: () -> Unit,
    val onLeave: () -> Unit,
    val onRematch: () -> Unit,
    val onNewMatch: () -> Unit,
    val onHome: () -> Unit,
    val onDeclineRematch: () -> Unit = {},
    val onReact: (Reaction) -> Unit = {},
)

private enum class Confirmation { RESIGN, LEAVE }

private const val LineRevealMillis = 900L
private const val OtherRevealMillis = 250L

@Composable
fun MatchScreen(
    state: MatchUiState,
    cues: Flow<GameCue>,
    actions: MatchActions,
    modifier: Modifier = Modifier,
) {
    GameFeedback(cues)
    var confirmation by rememberSaveable { mutableStateOf<Confirmation?>(null) }
    val result = state.result
    var resultVisible by remember { mutableStateOf(false) }
    LaunchedEffect(result) {
        if (result == null) {
            resultVisible = false
        } else {
            delay(if (result.reason is ResultReason.Line) LineRevealMillis else OtherRevealMillis)
            resultVisible = true
        }
    }
    LaunchedEffect(result) {
        if (result != null) confirmation = null
    }

    val requestLeave = { if (state.isOver) actions.onHome() else confirmation = Confirmation.LEAVE }
    val requestResign = { if (state.canResign) confirmation = Confirmation.RESIGN }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        onBackCompleted = requestLeave,
    )

    val acceptsKeys = state.turn == Turn.YOU && confirmation == null
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(XoTheme.colors.background)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (!acceptsKeys || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val cell = event.key.digit()?.let(::cellForKey) ?: return@onPreviewKeyEvent false
                if (state.cells[cell] == null) actions.onCell(cell)
                true
            },
    ) {
        val wide = maxWidth >= WideLayoutMinWidth
        val panelResult = result.takeIf { resultVisible }
        if (wide) {
            WideMatchLayout(state, onCell = actions.onCell, onLeave = requestLeave, onResign = requestResign, onReact = actions.onReact)
            ModalOverlay(visible = panelResult != null, style = OverlayStyle.CenteredDialog, scrimAlpha = 0.32f) {
                panelResult?.let { WideResultDialog(state, it, actions) }
            }
        } else {
            var collapsed by rememberSaveable(result) { mutableStateOf(false) }
            when {
                panelResult == null -> CompactMatchLayout(state, onCell = actions.onCell, onLeave = requestLeave, onResign = requestResign, onReact = actions.onReact)
                collapsed -> Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.navigationBars)) {
                        CompactMatchLayout(state, onCell = actions.onCell, onLeave = requestLeave, onResign = requestResign, onReact = actions.onReact)
                    }
                    ResultPeekBar(
                        title = resultTitle(panelResult.outcome),
                        titleColor = resultColor(panelResult.outcome, state.you.mark),
                        onExpand = { collapsed = false },
                    )
                }
                else -> CompactEndBackdrop(state)
            }
            ModalOverlay(
                visible = panelResult != null && !collapsed,
                style = OverlayStyle.BottomSheet,
                scrimAlpha = 0.28f,
                onDismiss = { collapsed = true },
                dismissLabel = tr("Hide result"),
            ) {
                panelResult?.let { CompactResultSheet(state, it, actions) }
            }
        }
    }

    RematchInviteHost(
        offer = state.rematchOffer.takeIf { resultVisible },
        onAccept = actions.onRematch,
        onDecline = actions.onDeclineRematch,
    )

    val notice = state.connectionNotice.takeIf { result == null }
    ModalOverlay(visible = notice != null && confirmation == null, style = OverlayStyle.CenteredDialog, scrimAlpha = 0.4f) {
        notice?.let { ConnectionNoticeCard(it, onLeave = requestLeave) }
    }

    when (confirmation) {
        Confirmation.RESIGN -> ConfirmDialog(
            title = tr("Resign this game?"),
            message = tr("{0} wins this game.", state.opponentShortName),
            confirmText = tr("Resign"),
            dismissText = tr("Keep playing"),
            onConfirm = {
                confirmation = null
                actions.onResign()
            },
            onDismiss = { confirmation = null },
        )
        Confirmation.LEAVE -> ConfirmDialog(
            title = tr("Leave match?"),
            message = tr("You will lose the whole match."),
            confirmText = tr("Leave match"),
            dismissText = tr("Keep playing"),
            onConfirm = {
                confirmation = null
                actions.onLeave()
            },
            onDismiss = { confirmation = null },
        )
        null -> Unit
    }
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
private fun CompactMatchLayout(
    state: MatchUiState,
    onCell: (Int) -> Unit,
    onLeave: () -> Unit,
    onResign: () -> Unit,
    onReact: (Reaction) -> Unit,
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val short = maxHeight < ShortScreenMaxHeight
    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (short) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        CompactHeader(state, onLeave = onLeave, onResign = onResign)
        WithReaction(state.opponentReaction) {
            PlayerStrip(
                name = state.opponent.name,
                detail = state.opponent.detail,
                avatar = state.opponent.avatar,
                mark = state.opponent.mark,
                active = state.turn == Turn.OPPONENT,
                dimmed = state.turn == Turn.YOU,
            )
        }
        TurnLabel(state, Modifier.fillMaxWidth())
        MatchTimeBar(state)
        Column(
            modifier = if (short) Modifier.fillMaxWidth() else Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            BoxWithConstraints(
                modifier = (if (short) Modifier else Modifier.weight(1f, fill = false)).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val side = if (short) ShortScreenBoardSize else if (maxWidth < maxHeight) maxWidth else maxHeight
                GameBoard(
                    cells = state.cells,
                    onCellClick = onCell.takeIf { state.turn == Turn.YOU },
                    highlightedCells = state.winningCells,
                    hintCells = if (LocalUserSettings.current.hints) state.hintCells else emptySet(),
                    modifier = Modifier.size(side),
                )
            }
            WithReaction(state.yourReaction) {
                PlayerStrip(
                    name = state.you.name,
                    detail = state.you.detail,
                    avatar = state.you.avatar,
                    mark = state.you.mark,
                    active = state.turn == Turn.YOU,
                    dimmed = state.turn == Turn.OPPONENT,
                )
            }
        }
        if (state.reactions.isNotEmpty()) {
            ReactionChips(state.reactions, onReact, Modifier.fillMaxWidth(), fill = true)
        }
        LinkButton(
            text = tr("Resign"),
            onClick = onResign,
            color = XoTheme.colors.danger,
            enabled = state.canResign,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

@Composable
internal fun MatchTimeBar(state: MatchUiState) {
    val total = state.totalSeconds ?: return
    val seconds = state.secondsLeft ?: return Spacer(Modifier.height(8.dp))
    val mark = if (state.turn == Turn.YOU) state.you.mark else state.opponent.mark
    TimeBar(secondsLeft = seconds, totalSeconds = total, color = markColor(mark))
}

@Composable
private fun CompactHeader(state: MatchUiState, onLeave: () -> Unit, onResign: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SquareIconButton(icon = XoIcons.Back, contentDescription = tr("Leave match"), onClick = onLeave)
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = state.title, style = MaterialTheme.typography.titleMedium, color = XoTheme.colors.text)
            Text(text = state.subtitle, style = MaterialTheme.typography.labelSmall, color = XoTheme.colors.textSecondary)
        }
        Box {
            var menuOpen by remember { mutableStateOf(false) }
            SquareIconButton(icon = XoIcons.More, contentDescription = tr("Match menu"), onClick = { menuOpen = true })
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                if (state.canResign) {
                    DropdownMenuItem(
                        text = { Text(tr("Resign"), color = XoTheme.colors.danger) },
                        onClick = {
                            menuOpen = false
                            onResign()
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text(tr("Leave match")) },
                    onClick = {
                        menuOpen = false
                        onLeave()
                    },
                )
            }
        }
    }
}

@Composable
internal fun TurnLabel(state: MatchUiState, modifier: Modifier = Modifier, large: Boolean = false) {
    Text(
        text = turnText(state),
        style = if (large) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineSmall,
        color = turnColor(state),
        textAlign = if (large) TextAlign.Start else TextAlign.Center,
        modifier = modifier
            .heightIn(min = if (large) 34.dp else 27.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun CompactEndBackdrop(state: MatchUiState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = 20.dp, end = 20.dp, top = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(text = state.title, style = MaterialTheme.typography.titleMedium, color = XoTheme.colors.text)
        GameBoard(
            cells = state.cells,
            highlightedCells = state.winningCells,
            hintCells = if (LocalUserSettings.current.hints) state.hintCells else emptySet(),
            spacing = 6.dp,
            cornerRadius = 22.dp,
            cellCornerRadius = 15.dp,
            markFraction = 0.66f,
            animateMarks = false,
            modifier = Modifier.width(280.dp),
        )
    }
}

@Composable
private fun CompactResultSheet(state: MatchUiState, result: MatchResult, actions: MatchActions) {
    MatchResultPanel(
        state = state,
        result = result,
        wide = false,
        actions = actions,
        modifier = Modifier
            .fillMaxWidth()
            .background(XoTheme.colors.surface, XoShapes.Sheet)
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(PaddingValues(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 28.dp)),
    )
}

@Composable
private fun WideResultDialog(state: MatchUiState, result: MatchResult, actions: MatchActions) {
    Box(Modifier.padding(24.dp)) {
        MatchResultPanel(
            state = state,
            result = result,
            wide = true,
            actions = actions,
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .background(XoTheme.colors.surface, XoShapes.Dialog)
                .padding(start = 32.dp, end = 32.dp, top = 36.dp, bottom = 28.dp)
                .verticalScroll(rememberScrollState()),
        )
    }
}
