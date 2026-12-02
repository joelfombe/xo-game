package com.game.xo_game.core.protocol

import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.engine.WinLine
import com.game.xo_game.core.series.GameEndReason
import com.game.xo_game.core.series.MoveTimeLimit
import com.game.xo_game.core.series.Seat
import com.game.xo_game.core.series.SeriesLength
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProtocolJsonTest {

    private val player = PlayerInfo(id = "p1", name = "Fox#4821", avatar = 2, platform = Platform.ANDROID)
    private val other = PlayerInfo(id = "p2", name = "Owl#1234", avatar = 0, platform = Platform.WEB)

    private val clientMessages: List<ClientMessage> = listOf(
        ClientMessage.Hello(token = null, name = "Fox#4821", avatar = 2, platform = Platform.WEB),
        ClientMessage.Hello(token = "abc", name = "Fox#4821", avatar = 2, platform = Platform.ANDROID),
        ClientMessage.CreateRoom(RoomSettings(SeriesLength.BEST_OF_THREE, HostMark.O, MoveTimeLimit.OFF)),
        ClientMessage.JoinRoom("K7Q4ZP"),
        ClientMessage.QuickMatch,
        ClientMessage.CancelQueue,
        ClientMessage.StartMatch,
        ClientMessage.Move(4),
        ClientMessage.Resign,
        ClientMessage.Rematch(accept = true),
        ClientMessage.Emote(Reaction.GG),
        ClientMessage.Leave,
    )

    private val serverMessages: List<ServerMessage> = listOf(
        ServerMessage.Welcome(token = "abc", profile = player, serverTime = 1_000),
        ServerMessage.RoomState(RoomView("K7Q4ZP", player, guest = null, RoomSettings(), expiresAt = 600_000)),
        ServerMessage.RoomState(RoomView("K7Q4ZP", player, other, RoomSettings(), expiresAt = null)),
        ServerMessage.RoomClosed(RoomClosedReason.EXPIRED),
        ServerMessage.MatchStarted(
            MatchInfo("m1", MatchMode.ROOM, Seat.SECOND, player, other, SeriesLength.BEST_OF_FIVE, MoveTimeLimit.TEN_SECONDS),
        ),
        ServerMessage.MatchState(
            MatchSnapshot(
                board = listOf(Mark.X, Mark.X, Mark.X, Mark.O, Mark.O, null, null, null, null),
                xSeat = Seat.FIRST,
                turn = null,
                gameNumber = 1,
                score = Score(1, 0, 0),
                moves = listOf(0, 3, 1, 4, 2),
                lastGame = GameSummary(Seat.FIRST, GameEndReason.LINE, listOf(WinLine.TOP_ROW)),
                turnTimeouts = 0,
                deadline = null,
                serverTime = 5_000,
            ),
        ),
        ServerMessage.OpponentDisconnected(deadline = 30_000, serverTime = 0),
        ServerMessage.OpponentReconnected,
        ServerMessage.MatchEnded(MatchResult(winner = null, reason = MatchEndReason.DECIDED, score = Score(1, 1, 1))),
        ServerMessage.RematchOffer(from = other, deadline = 15_000, serverTime = 0),
        ServerMessage.RematchDeclined,
        ServerMessage.EmoteReceived(Reaction.WOW),
        ServerMessage.Error(ErrorCode.ROOM_NOT_FOUND),
    )

    @Test
    fun everyClientMessageSurvivesARoundTrip() {
        clientMessages.forEach { message ->
            assertEquals(message, ProtocolJson.decodeClient(ProtocolJson.encode(message)))
        }
    }

    @Test
    fun everyServerMessageSurvivesARoundTrip() {
        serverMessages.forEach { message ->
            assertEquals(message, ProtocolJson.decodeServer(ProtocolJson.encode(message)))
        }
    }

    @Test
    fun messagesAreTaggedWithTheirName() {
        assertEquals("""{"type":"Move","cell":4}""", ProtocolJson.encode(ClientMessage.Move(4)))
        assertEquals("""{"type":"QuickMatch"}""", ProtocolJson.encode(ClientMessage.QuickMatch))
    }

    @Test
    fun helloCarriesTheProtocolVersion() {
        val json = ProtocolJson.encode(ClientMessage.Hello(null, "Fox#4821", 2, Platform.WEB))
        assertTrue(""""version":$PROTOCOL_VERSION""" in json, json)
    }

    @Test
    fun unknownFieldsAreIgnored() {
        assertEquals(ClientMessage.Move(4), ProtocolJson.decodeClient("""{"type":"Move","cell":4,"extra":true}"""))
    }

    @Test
    fun malformedOrUnknownMessagesDecodeToNull() {
        assertNull(ProtocolJson.decodeClient("not json"))
        assertNull(ProtocolJson.decodeClient("""{"type":"Teleport"}"""))
        assertNull(ProtocolJson.decodeClient("""{"type":"Move"}"""))
        assertNull(ProtocolJson.decodeServer("""{"type":"Error","code":"NOPE"}"""))
    }
}
