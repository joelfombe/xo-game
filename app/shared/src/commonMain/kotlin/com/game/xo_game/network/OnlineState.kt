package com.game.xo_game.network

import com.game.xo_game.core.protocol.MatchInfo
import com.game.xo_game.core.protocol.MatchMode
import com.game.xo_game.core.protocol.QUICK_MATCH_INTRO_MILLIS
import com.game.xo_game.core.protocol.MatchResult
import com.game.xo_game.core.protocol.MatchSnapshot
import com.game.xo_game.core.protocol.PlayerInfo
import com.game.xo_game.core.protocol.ProfileView
import com.game.xo_game.core.protocol.Reaction
import com.game.xo_game.core.protocol.RoomClosedReason
import com.game.xo_game.core.protocol.RoomView
import com.game.xo_game.core.protocol.ServerMessage

const val REACTION_SHOWN_MILLIS = 2_500L

enum class RematchStatus { AVAILABLE, REQUESTED, OPPONENT_DECLINED, CLOSED }

enum class ConnectionStatus { IDLE, CONNECTING, CONNECTED, RECONNECTING, UPDATE_REQUIRED }

data class OnlineState(
    val connection: ConnectionStatus = ConnectionStatus.IDLE,
    val profile: PlayerInfo? = null,
    val room: RoomView? = null,
    val roomClosed: RoomClosedReason? = null,
    val match: MatchInfo? = null,
    val snapshot: MatchSnapshot? = null,
    val turnEndsAt: Long? = null,
    val opponentAwayUntil: Long? = null,
    val result: MatchResult? = null,
    val searchingSince: Long? = null,
    val introEndsAt: Long? = null,
    val introIsRematch: Boolean = false,
    val rematch: RematchStatus = RematchStatus.AVAILABLE,
    val rematchOffer: PlayerInfo? = null,
    val rematchOfferEndsAt: Long? = null,
    val opponentReaction: Reaction? = null,
    val opponentReactionUntil: Long? = null,
    val yourReaction: Reaction? = null,
    val yourReactionUntil: Long? = null,
    val profileView: ProfileView? = null,
) {
    val isConnected: Boolean get() = connection == ConnectionStatus.CONNECTED

    fun reduce(message: ServerMessage, now: Long): OnlineState = when (message) {
        is ServerMessage.Welcome -> copy(
            connection = ConnectionStatus.CONNECTED,
            profile = message.profile,
            rematch = if (result != null) RematchStatus.CLOSED else rematch,
            rematchOffer = null,
            rematchOfferEndsAt = null,
        )
        is ServerMessage.RoomState -> copy(room = message.room, roomClosed = null, result = null)
        is ServerMessage.RoomClosed -> copy(room = null, roomClosed = message.reason)
        is ServerMessage.MatchStarted -> copy(
            room = null,
            searchingSince = null,
            rematch = RematchStatus.AVAILABLE,
            rematchOffer = null,
            rematchOfferEndsAt = null,
            introEndsAt = when {
                message.match.mode != MatchMode.QUICK_MATCH -> null
                message.match.matchId == match?.matchId -> introEndsAt
                else -> now + QUICK_MATCH_INTRO_MILLIS
            },
            introIsRematch = if (message.match.matchId == match?.matchId) introIsRematch else result != null,
            match = message.match,
            snapshot = null,
            turnEndsAt = null,
            opponentAwayUntil = null,
            result = null,
        )
        is ServerMessage.MatchState -> copy(
            snapshot = message.state,
            turnEndsAt = message.state.deadline?.let { now + (it - message.state.serverTime) },
        )
        is ServerMessage.OpponentDisconnected ->
            copy(opponentAwayUntil = now + (message.deadline - message.serverTime), turnEndsAt = null)
        ServerMessage.OpponentReconnected -> copy(opponentAwayUntil = null)
        is ServerMessage.MatchEnded -> copy(result = message.result, turnEndsAt = null, opponentAwayUntil = null)
        is ServerMessage.RematchOffer -> copy(
            rematchOffer = message.from,
            rematchOfferEndsAt = now + (message.deadline - message.serverTime),
        )
        ServerMessage.RematchDeclined -> copy(
            rematch = RematchStatus.OPPONENT_DECLINED,
            rematchOffer = null,
            rematchOfferEndsAt = null,
        )
        is ServerMessage.EmoteReceived -> copy(
            opponentReaction = message.emote,
            opponentReactionUntil = now + REACTION_SHOWN_MILLIS,
        )
        is ServerMessage.Profile -> copy(profileView = message.profile)
        is ServerMessage.Error -> this
    }

    fun clearGame(): OnlineState =
        OnlineState(connection = connection, profile = profile, profileView = profileView)
}
