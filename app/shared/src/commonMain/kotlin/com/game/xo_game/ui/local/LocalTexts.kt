package com.game.xo_game.ui.local

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.game.xo_game.core.series.GameEndReason
import com.game.xo_game.core.series.Seat
import com.game.xo_game.core.series.SeriesLength
import com.game.xo_game.local.LocalMatchUiState
import com.game.xo_game.ui.match.markTextColor
import com.game.xo_game.ui.theme.XoTheme

private val LocalMatchUiState.singleGame: Boolean
    get() = length == SeriesLength.SINGLE_GAME

internal fun LocalMatchUiState.turnText(): String {
    val last = lastGame
    val turn = turn
    return when {
        last != null -> {
            val winner = last.winner
            when {
                winner == null && singleGame -> "It's a draw"
                winner == null -> "Game ${last.gameNumber} is a draw"
                singleGame -> "${player(winner).name} wins!"
                else -> "${player(winner).name} wins game ${last.gameNumber}!"
            }
        }
        turn != null -> "${player(turn).name}'s turn"
        else -> ""
    }
}

@Composable
internal fun LocalMatchUiState.turnColor(): Color {
    val last = lastGame
    val seat = if (last != null) last.winner else turn
    return seat?.let { markTextColor(player(it).mark) } ?: XoTheme.colors.text
}

internal fun LocalMatchUiState.statusOf(seat: Seat, compact: Boolean): String {
    val last = lastGame
    if (last != null) {
        val suffix = if (singleGame) "" else " game ${last.gameNumber}"
        return when (last.winner) {
            null -> "Draw"
            seat -> "Won$suffix"
            else -> "Lost$suffix"
        }
    }
    if (turn != seat) return "Waiting"
    val seconds = secondsLeft
    return when {
        seconds != null -> "Your turn · $seconds s"
        compact -> "Your turn — pass the phone after"
        else -> "Your turn"
    }
}

internal fun LocalMatchUiState.rulesSummary(): String =
    "${length.label} · " + (timeLimit.seconds?.let { "$it s per move" } ?: "No timer")

internal fun LocalMatchUiState.gameProgress(): String = when {
    matchOver -> "Final"
    singleGame -> "Game 1"
    else -> "Game $gameNumber of ${length.games}"
}

internal fun LocalMatchUiState.resultTitle(): String {
    val winner = matchWinner ?: return "It's a draw"
    val name = player(winner).name
    return if (singleGame) "$name wins!" else "$name wins the match!"
}

internal fun LocalMatchUiState.resultMessage(): String {
    if (!singleGame) {
        val winner = matchWinner
        return if (winner == null) {
            val each = player1.wins
            "${length.label} · " + if (each == 0) "no wins" else "$each ${if (each == 1) "game" else "games"} each"
        } else {
            "${length.label} · ${player(winner).wins} ${if (player(winner).wins == 1) "game" else "games"} to ${player(winner.other).wins}"
        }
    }
    val last = lastGame ?: return ""
    val winner = last.winner
    return when (last.reason) {
        GameEndReason.LINE -> "${winner?.let { player(it).name }} got three in a line."
        GameEndReason.DRAW -> "Board full, no line. Well played."
        GameEndReason.TIMEOUT -> "${winner?.let { player(it.other).name }} ran out of time twice."
        GameEndReason.RESIGNATION -> ""
    }
}
