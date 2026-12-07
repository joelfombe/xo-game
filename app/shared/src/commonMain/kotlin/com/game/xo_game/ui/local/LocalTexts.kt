package com.game.xo_game.ui.local

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.game.xo_game.core.series.GameEndReason
import com.game.xo_game.core.series.Seat
import com.game.xo_game.core.series.SeriesLength
import com.game.xo_game.i18n.tr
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
                winner == null && singleGame -> tr("It's a draw")
                winner == null -> tr("Game {0} is a draw", last.gameNumber)
                singleGame -> tr("{0} wins!", player(winner).name)
                else -> tr("{0} wins game {1}!", player(winner).name, last.gameNumber)
            }
        }
        turn != null -> tr("{0}'s turn", player(turn).name) + (secondsLeft?.let { " · ${it.toString().padStart(2, '0')} s" } ?: "")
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
        val game = last.gameNumber
        return when (last.winner) {
            null -> tr("Draw")
            seat -> if (singleGame) tr("Won") else tr("Won game {0}", game)
            else -> if (singleGame) tr("Lost") else tr("Lost game {0}", game)
        }
    }
    return when {
        turn != seat -> tr("Waiting")
        compact -> tr("Your turn — pass the phone after")
        else -> tr("Your turn")
    }
}

internal fun LocalMatchUiState.rulesSummary(): String =
    "${length.label} · " + (timeLimit.seconds?.let { tr("{0} s per move", it) } ?: tr("No timer"))

internal fun LocalMatchUiState.gameProgress(): String = when {
    matchOver -> tr("Final")
    singleGame -> tr("Game {0}", 1)
    else -> tr("Game {0} of {1}", gameNumber, length.games)
}

internal fun LocalMatchUiState.resultTitle(): String {
    val winner = matchWinner ?: return tr("It's a draw")
    val name = player(winner).name
    return if (singleGame) tr("{0} wins!", name) else tr("{0} wins the match!", name)
}

internal fun LocalMatchUiState.resultMessage(): String {
    if (!singleGame) {
        val winner = matchWinner
        return if (winner == null) {
            val each = player1.wins
            "${length.label} · " + when (each) {
                0 -> tr("no wins")
                1 -> tr("{0} game each", each)
                else -> tr("{0} games each", each)
            }
        } else {
            val wins = player(winner).wins
            val losses = player(winner.other).wins
            "${length.label} · " + if (wins == 1) tr("{0} game to {1}", wins, losses) else tr("{0} games to {1}", wins, losses)
        }
    }
    val last = lastGame ?: return ""
    val winner = last.winner
    return when (last.reason) {
        GameEndReason.LINE -> tr("{0} got three in a line.", winner?.let { player(it).name })
        GameEndReason.DRAW -> tr("Board full, no line. Well played.")
        GameEndReason.TIMEOUT -> tr("{0} ran out of time twice.", winner?.let { player(it.other).name })
        GameEndReason.RESIGNATION -> ""
    }
}
