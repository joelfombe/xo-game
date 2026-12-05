package com.game.xo_game.server

import com.game.xo_game.core.protocol.MatchInfo
import com.game.xo_game.core.protocol.MatchMode
import com.game.xo_game.core.protocol.ServerMessage
import com.game.xo_game.core.series.MoveTimeLimit
import com.game.xo_game.core.series.Seat
import com.game.xo_game.core.series.Series
import kotlinx.coroutines.Job

class MatchSession(
    val id: String,
    val mode: MatchMode,
    val first: Player,
    val second: Player,
    val timeLimit: MoveTimeLimit,
    var series: Series,
) {
    var deadline: Long? = null
    var pausedRemaining: Long? = null
    var clockJob: Job? = null
    var nextGameJob: Job? = null
    var introJob: Job? = null
    var rematchFrom: Player? = null
    var rematchJob: Job? = null

    val players: List<Player> get() = listOf(first, second)

    val moveTimeMillis: Long? get() = timeLimit.seconds?.let { it * 1_000L }

    fun seatOf(player: Player): Seat = if (player === first) Seat.FIRST else Seat.SECOND

    fun opponentOf(player: Player): Player = if (player === first) second else first

    fun info(player: Player): MatchInfo =
        MatchInfo(id, mode, seatOf(player), first.info, second.info, series.length, timeLimit)

    fun broadcast(message: ServerMessage) = players.forEach { it.send(message) }

    fun cancelJobs() {
        clockJob?.cancel()
        nextGameJob?.cancel()
        introJob?.cancel()
        clockJob = null
        nextGameJob = null
        introJob = null
    }
}
