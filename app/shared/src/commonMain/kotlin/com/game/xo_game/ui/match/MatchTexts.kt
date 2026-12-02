package com.game.xo_game.ui.match

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.engine.WinLine
import com.game.xo_game.match.MatchResult
import com.game.xo_game.match.MatchUiState
import com.game.xo_game.match.Outcome
import com.game.xo_game.match.ResultReason
import com.game.xo_game.match.Turn
import com.game.xo_game.ui.theme.XoTheme

internal fun resultTitle(outcome: Outcome): String = when (outcome) {
    Outcome.WIN -> "You win!"
    Outcome.LOSS -> "You lose"
    Outcome.DRAW -> "It's a draw"
}

internal fun resultMessage(result: MatchResult, opponent: String): String = when (val reason = result.reason) {
    is ResultReason.Line -> when (result.outcome) {
        Outcome.LOSS -> "$opponent got ${reason.line.phrase}."
        else -> "${reason.line.phrase.replaceFirstChar { it.uppercase() }}. Nice one."
    }
    ResultReason.BoardFull -> "Board full, no line. Well played."
    ResultReason.Resignation -> if (result.outcome == Outcome.WIN) "$opponent resigned." else "You resigned."
    ResultReason.Timeout -> if (result.outcome == Outcome.WIN) {
        "$opponent ran out of time twice."
    } else {
        "You ran out of time twice."
    }
    ResultReason.Left -> if (result.outcome == Outcome.WIN) "$opponent left the match." else "You left the match."
    ResultReason.Disconnected -> if (result.outcome == Outcome.WIN) {
        "$opponent didn't come back in time."
    } else {
        "You didn't reconnect in time."
    }
}

private val WinLine.phrase: String
    get() = when (this) {
        WinLine.TOP_ROW, WinLine.MIDDLE_ROW, WinLine.BOTTOM_ROW -> "three in a row"
        WinLine.LEFT_COLUMN, WinLine.CENTER_COLUMN, WinLine.RIGHT_COLUMN -> "three in a column"
        WinLine.MAIN_DIAGONAL, WinLine.ANTI_DIAGONAL -> "three on a diagonal"
    }

internal fun turnText(state: MatchUiState): String {
    val result = state.result
    return when {
        result != null -> resultTitle(result.outcome)
        state.turn == Turn.YOU -> "Your turn"
        state.turn == Turn.OPPONENT -> "${state.opponentShortName}'s turn"
        else -> state.gameNote.orEmpty()
    }
}

@Composable
internal fun turnColor(state: MatchUiState): Color {
    val result = state.result
    return when {
        result != null -> resultColor(result.outcome, state.you.mark)
        state.turn == Turn.YOU -> markTextColor(state.you.mark)
        else -> XoTheme.colors.textSecondary
    }
}

@Composable
internal fun resultColor(outcome: Outcome, yourMark: Mark): Color = when (outcome) {
    Outcome.WIN -> markTextColor(yourMark)
    Outcome.LOSS, Outcome.DRAW -> XoTheme.colors.text
}

@Composable
internal fun markTextColor(mark: Mark): Color = when (mark) {
    Mark.X -> XoTheme.colors.markX
    Mark.O -> XoTheme.colors.markOText
}

internal fun cellForKey(digit: Int): Int? = if (digit in 1..9) digit - 1 else null
