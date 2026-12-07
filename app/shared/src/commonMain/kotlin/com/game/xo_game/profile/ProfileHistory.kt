package com.game.xo_game.profile

import com.game.xo_game.core.protocol.MatchMode
import com.game.xo_game.core.protocol.ProfileView
import com.game.xo_game.i18n.tr
import com.game.xo_game.online.label
import com.game.xo_game.ui.profile.HistoryRow

private const val MAX_ROWS = 20
private const val MINUTE = 60_000L
private const val HOUR = 60 * MINUTE
private const val DAY = 24 * HOUR

internal fun historyRows(view: ProfileView?, botGames: List<BotGame>, now: Long): List<HistoryRow> {
    val online = view?.history.orEmpty().map { entry ->
        val mode = when (entry.mode) {
            MatchMode.QUICK_MATCH -> tr("Quick match")
            MatchMode.ROOM -> if (entry.length.games > 1) tr("Private room · Bo{0}", entry.length.games) else tr("Private room")
        }
        val ago = view!!.serverTime - entry.endedAt
        ago to HistoryRow(
            title = tr("vs {0}", entry.opponent.name),
            detail = "$mode · ${entry.opponent.platform.label} · ${timeAgo(ago)}",
            avatar = entry.opponent.avatar,
            outcome = entry.outcome,
        )
    }
    val bot = botGames.map { game ->
        val ago = now - game.endedAt
        val level = game.difficulty.name.lowercase().replaceFirstChar { it.uppercase() }
        ago to HistoryRow(title = "Bot · ${tr(level)}", detail = tr("vs Bot · {0}", timeAgo(ago)), avatar = null, outcome = game.outcome)
    }
    return (online + bot).sortedBy { it.first }.take(MAX_ROWS).map { it.second }
}

internal fun timeAgo(millis: Long): String = when {
    millis < MINUTE -> tr("Just now")
    millis < HOUR -> tr("{0} min ago", millis / MINUTE)
    millis < DAY -> tr("{0} h ago", millis / HOUR)
    millis < 2 * DAY -> tr("Yesterday")
    else -> tr("{0} days ago", millis / DAY)
}
