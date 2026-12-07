package com.game.xo_game.online

import com.game.xo_game.core.engine.Board
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.protocol.MatchEndReason
import com.game.xo_game.core.protocol.MatchInfo
import com.game.xo_game.core.protocol.MatchMode
import com.game.xo_game.core.protocol.Platform
import com.game.xo_game.core.protocol.PlayerInfo
import com.game.xo_game.core.protocol.Reaction
import com.game.xo_game.core.protocol.Score
import com.game.xo_game.core.series.GameEndReason
import com.game.xo_game.core.series.Seat
import com.game.xo_game.i18n.tr
import com.game.xo_game.match.ConnectionNotice
import com.game.xo_game.match.MatchResult
import com.game.xo_game.match.MatchUiState
import com.game.xo_game.match.RematchOffer
import com.game.xo_game.network.RematchStatus
import com.game.xo_game.match.MoveEntry
import com.game.xo_game.match.Outcome
import com.game.xo_game.match.PlayerCard
import com.game.xo_game.match.ResultReason
import com.game.xo_game.match.Tally
import com.game.xo_game.match.Turn
import com.game.xo_game.network.ConnectionStatus
import com.game.xo_game.network.OnlineState

const val RECONNECT_SECONDS = 30

const val REMATCH_SECONDS = 15

internal val Platform.label: String
    get() = when (this) {
        Platform.ANDROID -> "Android"
        Platform.WEB -> "Web"
    }

internal val PlayerInfo.shortName: String get() = name.substringBefore('#').ifBlank { name }

internal fun MatchInfo.player(seat: Seat): PlayerInfo = if (seat == Seat.FIRST) first else second

internal fun Score.tallyFor(you: Seat): Tally = when (you) {
    Seat.FIRST -> Tally(firstWins, draws, secondWins)
    Seat.SECOND -> Tally(secondWins, draws, firstWins)
}

internal fun secondsUntil(deadline: Long?, now: Long): Int? =
    deadline?.let { ((it - now + 999) / 1000).coerceAtLeast(0).toInt() }

internal fun onlineMatchUiState(state: OnlineState, now: Long): MatchUiState? {
    val match = state.match ?: return null
    val snapshot = state.snapshot
    val you = match.you
    val opponent = you.other
    val xSeat = snapshot?.xSeat ?: Seat.FIRST
    fun markOf(seat: Seat) = if (seat == xSeat) Mark.X else Mark.O
    fun card(seat: Seat) = match.player(seat).let { PlayerCard(it.name, tr("Guest · {0}", tr(it.platform.label)), it.avatar, markOf(seat)) }
    val opponentName = match.player(opponent).shortName

    val lastGame = snapshot?.lastGame?.takeIf { snapshot.turn == null }
    val result = state.result?.let { ended ->
        val outcome = when (ended.winner) {
            null -> Outcome.DRAW
            you -> Outcome.WIN
            else -> Outcome.LOSS
        }
        val reason = when (ended.reason) {
            MatchEndReason.FORFEIT -> ResultReason.Left
            MatchEndReason.DISCONNECTED -> ResultReason.Disconnected
            MatchEndReason.DECIDED -> when (lastGame?.reason) {
                GameEndReason.LINE -> lastGame.winLines.firstOrNull()?.let { ResultReason.Line(it) } ?: ResultReason.BoardFull
                GameEndReason.RESIGNATION -> ResultReason.Resignation
                GameEndReason.TIMEOUT -> ResultReason.Timeout
                GameEndReason.DRAW, null -> ResultReason.BoardFull
            }
        }
        MatchResult(outcome, reason)
    }
    val turn = when (snapshot?.turn) {
        null -> Turn.NONE
        you -> Turn.YOU
        else -> Turn.OPPONENT
    }
    val gameOutcome = lastGame?.takeIf { result == null }?.let {
        when (it.winner) {
            null -> Outcome.DRAW
            you -> Outcome.WIN
            else -> Outcome.LOSS
        }
    }
    val gameNote = gameOutcome?.let {
        val number = snapshot.gameNumber
        when (it) {
            Outcome.DRAW -> tr("Game {0} is a draw", number)
            Outcome.WIN -> tr("You won game {0}", number)
            Outcome.LOSS -> tr("{0} won game {1}", opponentName, number)
        }
    }
    val notice = when {
        result != null -> null
        state.connection != ConnectionStatus.CONNECTED -> ConnectionNotice(null, null, RECONNECT_SECONDS)
        state.opponentAwayUntil != null ->
            ConnectionNotice(opponentName, secondsUntil(state.opponentAwayUntil, now), RECONNECT_SECONDS)
        else -> null
    }
    val games = match.length.games
    val timer = match.timeLimit.seconds?.let { tr("{0} s per move", it) } ?: tr("No timer")
    return MatchUiState(
        title = if (match.mode == MatchMode.QUICK_MATCH) tr("Quick match") else tr("Private room"),
        subtitle = if (games > 1) tr("Game {0} of {1} · {2}", snapshot?.gameNumber ?: 1, games, timer) else timer,
        you = card(you),
        opponent = card(opponent),
        opponentShortName = opponentName,
        cells = snapshot?.board ?: List(Board.CELL_COUNT) { null },
        winningCells = lastGame?.winLines?.flatMapTo(linkedSetOf()) { it.cells }.orEmpty(),
        turn = if (result != null) Turn.NONE else turn,
        moves = snapshot?.moves.orEmpty().mapIndexed { index, cell ->
            val mark = if (index % 2 == 0) Mark.X else Mark.O
            MoveEntry(index + 1, mark, cell, byYou = markOf(you) == mark)
        },
        tally = snapshot?.score?.tallyFor(you) ?: state.result?.score?.tallyFor(you) ?: Tally.ZERO,
        result = result,
        canResign = result == null && turn != Turn.NONE,
        canRematch = state.result?.reason == MatchEndReason.DECIDED &&
            state.rematch in setOf(RematchStatus.AVAILABLE, RematchStatus.REQUESTED),
        rematchWaiting = state.rematch == RematchStatus.REQUESTED,
        rematchNote = tr("{0} can't play again right now.", opponentName)
            .takeIf { result != null && state.rematch == RematchStatus.OPPONENT_DECLINED },
        reactions = Reaction.entries,
        opponentReaction = state.opponentReaction.takeIf { (state.opponentReactionUntil ?: 0) > now },
        yourReaction = state.yourReaction.takeIf { (state.yourReactionUntil ?: 0) > now },
        rematchOffer = state.rematchOffer?.let { from ->
            secondsUntil(state.rematchOfferEndsAt, now)?.takeIf { it > 0 && result != null }
                ?.let { RematchOffer(from.name, from.avatar, it, REMATCH_SECONDS) }
        },
        gameNote = gameNote,
        gameOutcome = gameOutcome,
        secondsLeft = secondsUntil(state.turnEndsAt, now).takeIf { result == null && turn != Turn.NONE },
        totalSeconds = match.timeLimit.seconds,
        connectionNotice = notice,
    )
}
