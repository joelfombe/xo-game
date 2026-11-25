package com.game.xo_game.ui.match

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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.match.MatchUiState
import com.game.xo_game.match.MoveEntry
import com.game.xo_game.match.Turn
import com.game.xo_game.ui.components.GameBoard
import com.game.xo_game.ui.components.MarkGlyph
import com.game.xo_game.ui.components.PlayerStrip
import com.game.xo_game.ui.components.SecondaryButton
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
) {
    Column(Modifier.fillMaxSize()) {
        WideTopBar(state, onLeave)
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
                Aside(state, onResign)
            }
        }
    }
}

@Composable
private fun WideTopBar(state: MatchUiState, onLeave: () -> Unit) {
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
                modifier = Modifier.clearAndSetSemantics { contentDescription = "XO" },
            ) {
                MarkGlyph(mark = Mark.X, strokeWidth = 7f, modifier = Modifier.size(30.dp))
                MarkGlyph(mark = Mark.O, strokeWidth = 7f, modifier = Modifier.size(30.dp))
            }
            Text(
                text = state.title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.text,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = state.subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp),
                color = colors.textSecondary,
                modifier = Modifier
                    .background(colors.background, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
            Spacer(Modifier.weight(1f))
            SecondaryButton(
                text = "Leave",
                onClick = onLeave,
                height = 44.dp,
                color = colors.text,
                borderColor = colors.border,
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
        PlayerStrip(
            name = state.opponent.name,
            detail = state.opponent.detail,
            avatar = state.opponent.avatar,
            mark = state.opponent.mark,
            active = state.turn == Turn.OPPONENT,
            horizontalPadding = 16.dp,
        )
        GameBoard(
            cells = state.cells,
            onCellClick = onCell.takeIf { state.turn == Turn.YOU },
            highlightedCells = state.winningCells,
            spacing = 10.dp,
            cornerRadius = 30.dp,
            cellCornerRadius = 22.dp,
            showCellKeys = true,
            modifier = Modifier.fillMaxWidth(),
        )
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

@Composable
private fun Aside(state: MatchUiState, onResign: () -> Unit) {
    val colors = XoTheme.colors
    Column(
        modifier = Modifier.width(AsideWidth),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Panel {
            TurnLabel(state, Modifier.fillMaxWidth(), large = true)
            Text(
                text = "Tip: press keys 1–9 to play a cell.",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = MaterialTheme.typography.bodyMedium.fontWeight),
                color = colors.textSecondary,
            )
        }
        Panel {
            Text(
                text = "Moves",
                style = MaterialTheme.typography.titleMedium,
                color = colors.text,
                modifier = Modifier.semantics { heading() },
            )
            if (state.moves.isEmpty()) {
                Text(text = "No moves yet.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            }
            state.moves.forEach { MoveRow(it, state.opponentShortName) }
        }
        SecondaryButton(
            text = "Resign",
            onClick = onResign,
            enabled = state.canResign,
            height = 48.dp,
            color = colors.danger,
            borderColor = colors.danger.copy(alpha = 0.3f),
            textStyle = MaterialTheme.typography.labelLarge,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Panel(content: @Composable () -> Unit) {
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
private fun MoveRow(move: MoveEntry, opponent: String) {
    val colors = XoTheme.colors
    val who = if (move.byYou) "You" else opponent
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${move.number}.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            modifier = Modifier.width(22.dp),
        )
        Text(text = move.mark.name, style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp), color = markTextColor(move.mark))
        Text(text = "$who · cell ${move.cell + 1}", style = MaterialTheme.typography.bodyMedium, color = colors.text)
    }
}
