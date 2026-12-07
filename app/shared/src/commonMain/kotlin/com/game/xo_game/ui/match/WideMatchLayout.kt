package com.game.xo_game.ui.match

import com.game.xo_game.i18n.tr
import com.game.xo_game.ui.feedback.LocalUserSettings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.match.MatchUiState
import com.game.xo_game.match.Turn
import com.game.xo_game.ui.components.GameBoard
import com.game.xo_game.ui.components.MarkGlyph
import com.game.xo_game.ui.components.PlayerStrip
import com.game.xo_game.core.protocol.Reaction
import com.game.xo_game.ui.components.SecondaryButton
import com.game.xo_game.ui.components.SecondaryVariant
import com.game.xo_game.ui.components.XoCard
import com.game.xo_game.ui.theme.XoTheme

private val AsideWidth = 360.dp
private val MaxBoardWidth = 520.dp
private val MinBoardWidth = 280.dp
private val ColumnGap = 32.dp
private val ContentPadding = PaddingValues(horizontal = 24.dp, vertical = 32.dp)
private val StripsHeight = 62.dp * 2 + 14.dp * 2
private val PanelShape = RoundedCornerShape(22.dp)

@Composable
internal fun WideMatchLayout(
    state: MatchUiState,
    onCell: (Int) -> Unit,
    onLeave: () -> Unit,
    onResign: () -> Unit,
    onReact: (Reaction) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        WideTopBar(title = state.title, subtitle = state.subtitle, leaveText = tr("Leave"), onLeave = onLeave)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val byWidth = maxWidth - AsideWidth - ColumnGap - 48.dp
            val byHeight = maxHeight - 64.dp - StripsHeight
            val boardSize = minOf(MaxBoardWidth, byWidth, byHeight).coerceAtLeast(MinBoardWidth)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(ContentPadding),
                horizontalArrangement = Arrangement.spacedBy(ColumnGap, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.Top,
            ) {
                BoardColumn(state, boardSize, onCell)
                Aside(state, onResign, onReact)
            }
        }
    }
}

@Composable
internal fun WideTopBar(title: String, subtitle: String, leaveText: String, onLeave: () -> Unit) {
    val colors = XoTheme.colors
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .padding(horizontal = 32.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.clearAndSetSemantics { contentDescription = "XO"; role = Role.Image },
            ) {
                MarkGlyph(mark = Mark.X, strokeWidth = 7f, modifier = Modifier.size(30.dp))
                MarkGlyph(mark = Mark.O, strokeWidth = 7f, modifier = Modifier.size(30.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.text,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp),
                color = colors.textSecondary,
                modifier = Modifier
                    .background(colors.background, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
            Spacer(Modifier.weight(1f))
            SecondaryButton(
                text = leaveText,
                onClick = onLeave,
                height = 44.dp,
                variant = SecondaryVariant.Neutral,
                textStyle = MaterialTheme.typography.labelLarge,
            )
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(colors.borderSoft))
    }
}

@Composable
private fun BoardColumn(state: MatchUiState, boardSize: Dp, onCell: (Int) -> Unit) {
    Column(
        modifier = Modifier.width(boardSize),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        WithReaction(state.opponentReaction) {
            PlayerStrip(
                name = state.opponent.name,
                detail = state.opponent.detail,
                avatar = state.opponent.avatar,
                mark = state.opponent.mark,
                active = state.turn == Turn.OPPONENT,
                horizontalPadding = 16.dp,
            )
        }
        GameBoard(
            cells = state.cells,
            onCellClick = onCell.takeIf { state.turn == Turn.YOU },
            highlightedCells = state.winningCells,
            hintCells = if (LocalUserSettings.current.hints) state.hintCells else emptySet(),
            spacing = 10.dp,
            cornerRadius = 30.dp,
            cellCornerRadius = 22.dp,
            showCellKeys = true,
            modifier = Modifier.fillMaxWidth(),
        )
        WithReaction(state.yourReaction) {
            PlayerStrip(
                name = state.you.name,
                detail = state.you.detail,
                avatar = state.you.avatar,
                mark = state.you.mark,
                active = state.turn == Turn.YOU,
                horizontalPadding = 16.dp,
            )
        }
    }
}

@Composable
private fun Aside(state: MatchUiState, onResign: () -> Unit, onReact: (Reaction) -> Unit) {
    val colors = XoTheme.colors
    Column(
        modifier = Modifier.width(AsideWidth),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AsidePanel {
            TurnLabel(state, Modifier.fillMaxWidth(), large = true)
            MatchTimeBar(state)
            Text(
                text = tr("Tip: press keys 1 to 9 to play a cell."),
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
            state.moves.forEach { MoveRow(it.number, it.mark, if (it.byYou) tr("You") else state.opponentShortName, it.cell) }
        }
        if (state.reactions.isNotEmpty()) {
            AsidePanel {
                Text(
                    text = tr("Reactions"),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                    modifier = Modifier.semantics { heading() },
                )
                ReactionChips(state.reactions, onReact, Modifier.fillMaxWidth(), fill = false)
            }
        }
        SecondaryButton(
            text = tr("Resign"),
            onClick = onResign,
            enabled = state.canResign,
            height = 48.dp,
            variant = SecondaryVariant.Danger,
            textStyle = MaterialTheme.typography.labelLarge,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun AsidePanel(content: @Composable () -> Unit) {
    XoCard(
        modifier = Modifier.fillMaxWidth(),
        shape = PanelShape,
        borderColor = null,
        contentPadding = PaddingValues(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

@Composable
internal fun MoveRow(number: Int, mark: Mark, who: String, cell: Int) {
    val colors = XoTheme.colors
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$number.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            modifier = Modifier.width(22.dp),
        )
        Text(text = mark.name, style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp), color = markTextColor(mark))
        Text(text = tr("{0} · cell {1}", who, cell + 1), style = MaterialTheme.typography.bodyMedium, color = colors.text)
    }
}
