package com.game.xo_game.ui.local

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.i18n.tr
import com.game.xo_game.local.LocalMatchUiState
import com.game.xo_game.ui.components.Confetti
import com.game.xo_game.ui.components.LinkButton
import com.game.xo_game.ui.components.MarkGlyph
import com.game.xo_game.ui.components.PrimaryButton
import com.game.xo_game.ui.components.SecondaryButton
import com.game.xo_game.ui.components.Trophy
import com.game.xo_game.ui.match.markTextColor
import com.game.xo_game.ui.theme.XoTheme

@Composable
internal fun LocalResultPanel(
    state: LocalMatchUiState,
    wide: Boolean,
    actions: LocalMatchActions,
    modifier: Modifier = Modifier,
) {
    val colors = XoTheme.colors
    val winner = state.matchWinner
    Box(modifier) {
        if (winner != null) Confetti(Modifier.matchParentSize())
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (winner != null) {
                Trophy(size = if (wide) 72.dp else 64.dp)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.clearAndSetSemantics { }) {
                    MarkGlyph(mark = Mark.X, strokeWidth = 7f, modifier = Modifier.size(48.dp))
                    MarkGlyph(mark = Mark.O, strokeWidth = 7f, modifier = Modifier.size(48.dp))
                }
            }
            Text(
                text = state.resultTitle(),
                style = MaterialTheme.typography.displayMedium.copy(fontSize = if (wide) 40.sp else 34.sp),
                color = winner?.let { markTextColor(state.player(it).mark) } ?: colors.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = state.resultMessage(),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = if (wide) 16.sp else 15.sp),
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            ScoreRow(state, fill = false)
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = if (wide) 8.dp else 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PrimaryButton(text = tr("Play again"), onClick = actions.onPlayAgain, modifier = Modifier.fillMaxWidth())
                SecondaryButton(text = tr("Change players"), onClick = actions.onChangePlayers, modifier = Modifier.fillMaxWidth())
            }
            LinkButton(text = tr("Back to home"), onClick = actions.onHome)
            Text(
                text = tr(LocalFootnote),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = if (wide) 13.sp else 12.sp),
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}
