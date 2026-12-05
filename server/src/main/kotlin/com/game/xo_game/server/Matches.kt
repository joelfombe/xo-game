package com.game.xo_game.server

import com.game.xo_game.core.protocol.HistoryEntry
import com.game.xo_game.core.protocol.MatchMode
import com.game.xo_game.core.protocol.MatchOutcome
import com.game.xo_game.core.protocol.PlayerInfo
import com.game.xo_game.core.protocol.PlayerStats
import com.game.xo_game.core.series.Seat
import com.game.xo_game.core.series.SeriesLength

data class MatchRecord(
    val id: String,
    val mode: MatchMode,
    val length: SeriesLength,
    val first: PlayerInfo,
    val second: PlayerInfo,
    val winner: Seat?,
    val endedAt: Long,
) {
    fun entryFor(playerId: String): HistoryEntry? {
        val seat = when (playerId) {
            first.id -> Seat.FIRST
            second.id -> Seat.SECOND
            else -> return null
        }
        val outcome = when (winner) {
            null -> MatchOutcome.DRAW
            seat -> MatchOutcome.WIN
            else -> MatchOutcome.LOSS
        }
        return HistoryEntry(id, if (seat == Seat.FIRST) second else first, mode, length, outcome, endedAt)
    }
}

interface MatchStore {
    fun record(match: MatchRecord)

    fun historyOf(playerId: String): List<HistoryEntry>
}

class InMemoryMatchStore : MatchStore {
    private val matches = mutableListOf<MatchRecord>()

    @Synchronized
    override fun record(match: MatchRecord) {
        matches += match
    }

    @Synchronized
    override fun historyOf(playerId: String): List<HistoryEntry> =
        matches.mapNotNull { it.entryFor(playerId) }.sortedBy { it.endedAt }
}

fun statsOf(chronological: List<HistoryEntry>): PlayerStats {
    var best = 0
    var current = 0
    chronological.forEach { entry ->
        current = if (entry.outcome == MatchOutcome.WIN) current + 1 else 0
        best = maxOf(best, current)
    }
    return PlayerStats(
        games = chronological.size,
        wins = chronological.count { it.outcome == MatchOutcome.WIN },
        draws = chronological.count { it.outcome == MatchOutcome.DRAW },
        losses = chronological.count { it.outcome == MatchOutcome.LOSS },
        bestStreak = best,
        currentStreak = current,
    )
}
