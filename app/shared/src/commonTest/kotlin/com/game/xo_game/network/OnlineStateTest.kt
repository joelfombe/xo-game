package com.game.xo_game.network

import com.game.xo_game.core.protocol.HostMark
import com.game.xo_game.core.protocol.MatchEndReason
import com.game.xo_game.core.protocol.MatchInfo
import com.game.xo_game.core.protocol.MatchMode
import com.game.xo_game.core.protocol.MatchResult
import com.game.xo_game.core.protocol.MatchSnapshot
import com.game.xo_game.core.protocol.Platform
import com.game.xo_game.core.protocol.PlayerInfo
import com.game.xo_game.core.protocol.Reaction
import com.game.xo_game.core.protocol.RoomClosedReason
import com.game.xo_game.core.protocol.RoomSettings
import com.game.xo_game.core.protocol.RoomView
import com.game.xo_game.core.protocol.Score
import com.game.xo_game.core.protocol.ServerMessage
import com.game.xo_game.core.series.MoveTimeLimit
import com.game.xo_game.core.series.Seat
import com.game.xo_game.core.series.SeriesLength
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OnlineStateTest {

    private val host = PlayerInfo("h", "Fox#1111", 0, Platform.WEB)
    private val guest = PlayerInfo("g", "Owl#2222", 1, Platform.ANDROID)
    private val room = RoomView("K7Q4ZP", host, guest, RoomSettings(hostMark = HostMark.X), expiresAt = null)
    private val match = MatchInfo("m", MatchMode.ROOM, Seat.FIRST, host, guest, SeriesLength.SINGLE_GAME, MoveTimeLimit.FIFTEEN_SECONDS)

    private fun snapshot(deadline: Long?, serverTime: Long) = MatchSnapshot(
        board = List(9) { null },
        xSeat = Seat.FIRST,
        turn = Seat.FIRST,
        gameNumber = 1,
        score = Score(0, 0, 0),
        moves = emptyList(),
        lastGame = null,
        turnTimeouts = 0,
        deadline = deadline,
        serverTime = serverTime,
    )

    @Test
    fun theTurnDeadlineIsConvertedToTheLocalClock() {
        val state = OnlineState().reduce(ServerMessage.MatchState(snapshot(deadline = 90_000, serverTime = 80_000)), now = 500)
        assertEquals(10_500, state.turnEndsAt)
        assertNull(OnlineState().reduce(ServerMessage.MatchState(snapshot(null, 80_000)), now = 500).turnEndsAt)
    }

    @Test
    fun aMatchReplacesTheRoom() {
        val state = OnlineState(room = room).reduce(ServerMessage.MatchStarted(match), now = 0)
        assertNull(state.room)
        assertEquals(match, state.match)
    }

    @Test
    fun anAwayOpponentStopsTheCountdownUntilTheNextState() {
        val playing = OnlineState(match = match).reduce(ServerMessage.MatchState(snapshot(15_000, 0)), now = 0)
        val away = playing.reduce(ServerMessage.OpponentDisconnected(deadline = 40_000, serverTime = 10_000), now = 2_000)
        assertEquals(32_000, away.opponentAwayUntil)
        assertNull(away.turnEndsAt)
        assertNull(away.reduce(ServerMessage.OpponentReconnected, now = 3_000).opponentAwayUntil)
    }

    @Test
    fun theResultStopsTheClocks() {
        val result = MatchResult(Seat.FIRST, MatchEndReason.DECIDED, Score(1, 0, 0))
        val state = OnlineState(turnEndsAt = 1, opponentAwayUntil = 2).reduce(ServerMessage.MatchEnded(result), now = 0)
        assertEquals(result, state.result)
        assertNull(state.turnEndsAt)
        assertNull(state.opponentAwayUntil)
    }

    @Test
    fun aRematchOfferExpiresOnTheLocalClock() {
        val offered = OnlineState(match = match).reduce(ServerMessage.RematchOffer(guest, deadline = 25_000, serverTime = 10_000), now = 1_000)
        assertEquals(guest, offered.rematchOffer)
        assertEquals(16_000, offered.rematchOfferEndsAt)

        val declined = offered.reduce(ServerMessage.RematchDeclined, now = 2_000)
        assertEquals(RematchStatus.OPPONENT_DECLINED, declined.rematch)
        assertNull(declined.rematchOffer)
        assertEquals(RematchStatus.AVAILABLE, declined.reduce(ServerMessage.MatchStarted(match.copy(matchId = "n")), now = 3_000).rematch)
    }

    @Test
    fun aQuickMatchStartsWithAnIntro() {
        val quick = match.copy(mode = MatchMode.QUICK_MATCH)
        val started = OnlineState(searchingSince = 0).reduce(ServerMessage.MatchStarted(quick), now = 1_000)
        assertNull(started.searchingSince)
        assertEquals(4_000, started.introEndsAt)
        assertEquals(4_000, started.reduce(ServerMessage.MatchStarted(quick), now = 2_000).introEndsAt)
    }

    @Test
    fun aReactionIsShownForAWhile() {
        val state = OnlineState(match = match).reduce(ServerMessage.EmoteReceived(Reaction.GG), now = 1_000)
        assertEquals(Reaction.GG, state.opponentReaction)
        assertEquals(1_000 + REACTION_SHOWN_MILLIS, state.opponentReactionUntil)
    }

    @Test
    fun aClosedRoomIsRemembered() {
        val state = OnlineState(room = room).reduce(ServerMessage.RoomClosed(RoomClosedReason.HOST_LEFT), now = 0)
        assertNull(state.room)
        assertEquals(RoomClosedReason.HOST_LEFT, state.roomClosed)
    }

    @Test
    fun clearingTheGameKeepsTheConnection() {
        val state = OnlineState(connection = ConnectionStatus.CONNECTED, profile = host, room = room, match = match)
        assertEquals(OnlineState(connection = ConnectionStatus.CONNECTED, profile = host), state.clearGame())
    }
}
