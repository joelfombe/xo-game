package com.game.xo_game.profile

import com.game.xo_game.core.protocol.MatchMode
import com.game.xo_game.core.protocol.ProfileView
import com.game.xo_game.online.label
import com.game.xo_game.ui.profile.HistoryRow

private const val MAX_ROWS = 20
private const val MINUTE = 60_000L
private const val HOUR = 60 * MINUTE
private const val DAY = 24 * HOUR

internal fun historyRows(view: ProfileView?, botGames: List<BotGame>, now: Long): List<HistoryRow> {
    val online = view?.history.orEmpty().map { entry ->
        val mode = when (entry.mode) {
            MatchMode.QUICK_MATCH -> "Quick match"
            MatchMode.ROOM -> if (entry.length.games > 1) "Private room · Bo${entry.length.games}" else "Private room"
        }
        val ago = view!!.serverTime - entry.endedAt
        ago to HistoryRow(
            title = "vs ${entry.opponent.name}",
            detail = "$mode · ${entry.opponent.platform.label} · ${timeAgo(ago)}",
            avatar = entry.opponent.avatar,
            outcome = entry.outcome,
        )
    }
    val bot = botGames.map { game ->
        val ago = now - game.endedAt
        val level = game.difficulty.name.lowercase().replaceFirstChar { it.uppercase() }
        ago to HistoryRow(title = "Bot · $level", detail = "vs Bot · ${timeAgo(ago)}", avatar = null, outcome = game.outcome)
    }
    return (online + bot).sortedBy { it.first }.take(MAX_ROWS).map { it.second }
}

internal fun timeAgo(millis: Long): String = when {
    millis < MINUTE -> "Just now"
    millis < HOUR -> "${millis / MINUTE} min ago"
    millis < DAY -> "${millis / HOUR} h ago"
    millis < 2 * DAY -> "Yesterday"
    else -> "${millis / DAY} days ago"
}
