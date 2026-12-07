package com.game.xo_game.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.xo_game.core.engine.Board
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.i18n.tr
import com.game.xo_game.ui.theme.XoTheme

private const val MarkDrawMillis = 260

@Composable
fun GameBoard(
    cells: List<Mark?>,
    modifier: Modifier = Modifier,
    onCellClick: ((Int) -> Unit)? = null,
    highlightedCells: Set<Int> = emptySet(),
    hintCells: Set<Int> = emptySet(),
    spacing: Dp = 8.dp,
    cornerRadius: Dp = 26.dp,
    cellCornerRadius: Dp = 18.dp,
    markFraction: Float = 0.62f,
    animateMarks: Boolean = true,
    showCellKeys: Boolean = false,
    background: Color = XoTheme.colors.border,
) {
    require(cells.size == Board.CELL_COUNT) { "A board needs ${Board.CELL_COUNT} cells, got ${cells.size}" }
    val colors = XoTheme.colors
    val boardShape = RoundedCornerShape(cornerRadius)
    val cellShape = RoundedCornerShape(cellCornerRadius)
    Column(
        modifier = modifier
            .aspectRatio(1f)
            .clip(boardShape)
            .background(background)
            .padding(spacing),
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        repeat(Board.SIZE) { row ->
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(spacing),
            ) {
                repeat(Board.SIZE) { column ->
                    val index = row * Board.SIZE + column
                    BoardCell(
                        index = index,
                        mark = cells[index],
                        highlighted = index in highlightedCells,
                        hint = index in hintCells && cells[index] == null,
                        onClick = onCellClick?.takeIf { cells[index] == null }?.let { { it(index) } },
                        shape = cellShape,
                        markFraction = markFraction,
                        animateMark = animateMarks,
                        showKey = showCellKeys,
                        modifier = Modifier.weight(1f).fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun BoardCell(
    index: Int,
    mark: Mark?,
    highlighted: Boolean,
    hint: Boolean,
    onClick: (() -> Unit)?,
    shape: RoundedCornerShape,
    markFraction: Float,
    animateMark: Boolean,
    showKey: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = XoTheme.colors
    val background by animateColorAsState(
        when {
            highlighted -> colors.winHighlight
            hint -> colors.blueContainer
            else -> colors.surface
        },
    )
    val description = tr("Cell {0}, {1}", index + 1, mark?.name ?: tr("empty")) + if (hint) tr(", winning move") else ""
    Box(
        modifier = modifier
            .clip(shape)
            .background(background)
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClickLabel = tr("Play here"), onClick = onClick)
                } else {
                    Modifier
                },
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (showKey) {
            Text(
                text = "${index + 1}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp),
                color = colors.textSecondary.copy(alpha = 0.6f),
                modifier = Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 10.dp).clearAndSetSemantics { },
            )
        }
        if (hint) {
            Box(Modifier.fillMaxSize(0.22f).clip(CircleShape).background(colors.action))
        }
        if (mark != null) {
            val progress = remember(mark) { Animatable(if (animateMark) 0f else 1f) }
            LaunchedEffect(mark) {
                progress.animateTo(1f, tween(MarkDrawMillis, easing = FastOutSlowInEasing))
            }
            MarkGlyph(
                mark = mark,
                progress = progress.value,
                modifier = Modifier.fillMaxSize(markFraction),
            )
        }
    }
}
