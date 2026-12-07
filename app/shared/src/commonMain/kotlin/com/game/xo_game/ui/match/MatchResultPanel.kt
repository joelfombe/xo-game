package com.game.xo_game.ui.match

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.i18n.tr
import com.game.xo_game.match.MatchResult
import com.game.xo_game.match.MatchUiState
import com.game.xo_game.match.Outcome
import com.game.xo_game.ui.components.Confetti
import com.game.xo_game.ui.components.LinkButton
import com.game.xo_game.ui.components.MarkGlyph
import com.game.xo_game.ui.components.PrimaryButton
import com.game.xo_game.ui.components.SecondaryButton
import com.game.xo_game.ui.components.Trophy
import com.game.xo_game.ui.theme.XoTheme

@Composable
internal fun MatchResultPanel(
    state: MatchUiState,
    result: MatchResult,
    wide: Boolean,
    actions: MatchActions,
    modifier: Modifier = Modifier,
) {
    val colors = XoTheme.colors
    Box(modifier) {
        if (result.outcome == Outcome.WIN) {
            Confetti(Modifier.matchParentSize())
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ResultArt(result.outcome, state.you.mark, if (wide) 72 else 64)
            Text(
                text = resultTitle(result.outcome),
                style = if (wide) MaterialTheme.typography.displayLarge else MaterialTheme.typography.displayMedium,
                color = resultColor(result.outcome, state.you.mark),
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = resultMessage(result, state.opponentShortName),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = if (wide) 16.sp else 15.sp),
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            TallyBox(state, wide)
            state.rematchNote?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
            if (wide) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (state.canRematch) {
                        RematchButton(state, actions, Modifier.weight(1f))
                    }
                    SecondaryButton(
                        text = tr("New match"),
                        onClick = actions.onNewMatch,
                        height = 56.dp,
                        textStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp),
                        modifier = Modifier.weight(1f),
                    )
                }
                LinkButton(text = tr("Back to home"), onClick = actions.onHome)
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (state.canRematch) {
                        RematchButton(state, actions, Modifier.fillMaxWidth())
                        SecondaryButton(text = tr("New match"), onClick = actions.onNewMatch, modifier = Modifier.fillMaxWidth())
                    } else {
                        PrimaryButton(text = tr("New match"), onClick = actions.onNewMatch, modifier = Modifier.fillMaxWidth())
                    }
                    LinkButton(text = tr("Back to home"), onClick = actions.onHome)
                }
            }
        }
    }
}

@Composable
private fun ResultArt(outcome: Outcome, yourMark: Mark, size: Int) {
    when (outcome) {
        Outcome.WIN -> Trophy(size = size.dp)
        Outcome.DRAW -> Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.clearAndSetSemantics { },
        ) {
            MarkGlyph(mark = Mark.X, strokeWidth = 7f, modifier = Modifier.size((size * 0.75f).dp))
            MarkGlyph(mark = Mark.O, strokeWidth = 7f, modifier = Modifier.size((size * 0.75f).dp))
        }
        Outcome.LOSS -> MarkGlyph(
            mark = yourMark.opponent,
            strokeWidth = 7f,
            modifier = Modifier.size((size * 0.75f).dp).clearAndSetSemantics { },
        )
    }
}

@Composable
private fun TallyBox(state: MatchUiState, wide: Boolean) {
    val colors = XoTheme.colors
    val tally = state.tally
    val description = tr("Score: you {0}, draws {1}, {2} {3}", tally.you, tally.draws, state.opponentShortName, tally.opponent)
    Row(
        modifier = Modifier
            .background(colors.background, RoundedCornerShape(18.dp))
            .padding(horizontal = if (wide) 24.dp else 20.dp, vertical = 12.dp)
            .clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(if (wide) 24.dp else 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TallyItem(tally.you, tr("You"), markTextColor(state.you.mark), wide)
        TallyItem(tally.draws, tr("Draws"), colors.textSecondary, wide)
        TallyItem(tally.opponent, state.opponentShortName, markTextColor(state.opponent.mark), wide)
    }
}

@Composable
internal fun TallyItem(value: Int, label: String, color: Color, wide: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = if (wide) 28.sp else 26.sp),
            color = color,
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = XoTheme.colors.textSecondary)
    }
}

@Composable
private fun RematchButton(state: MatchUiState, actions: MatchActions, modifier: Modifier) {
    PrimaryButton(
        text = if (state.rematchWaiting) tr("Waiting for {0}…", state.opponentShortName) else tr("Rematch"),
        onClick = actions.onRematch,
        enabled = !state.rematchWaiting,
        modifier = modifier,
    )
}
