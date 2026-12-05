package com.game.xo_game.core.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface ServerMessage {

    @Serializable
    @SerialName("Welcome")
    data class Welcome(val token: String, val profile: PlayerInfo, val serverTime: Long) : ServerMessage

    @Serializable
    @SerialName("RoomState")
    data class RoomState(val room: RoomView) : ServerMessage

    @Serializable
    @SerialName("RoomClosed")
    data class RoomClosed(val reason: RoomClosedReason) : ServerMessage

    @Serializable
    @SerialName("MatchStarted")
    data class MatchStarted(val match: MatchInfo) : ServerMessage

    @Serializable
    @SerialName("MatchState")
    data class MatchState(val state: MatchSnapshot) : ServerMessage

    @Serializable
    @SerialName("OpponentDisconnected")
    data class OpponentDisconnected(val deadline: Long, val serverTime: Long) : ServerMessage

    @Serializable
    @SerialName("OpponentReconnected")
    data object OpponentReconnected : ServerMessage

    @Serializable
    @SerialName("MatchEnded")
    data class MatchEnded(val result: MatchResult) : ServerMessage

    @Serializable
    @SerialName("RematchOffer")
    data class RematchOffer(val from: PlayerInfo, val deadline: Long, val serverTime: Long) : ServerMessage

    @Serializable
    @SerialName("RematchDeclined")
    data object RematchDeclined : ServerMessage

    @Serializable
    @SerialName("EmoteReceived")
    data class EmoteReceived(val emote: Reaction) : ServerMessage

    @Serializable
    @SerialName("Profile")
    data class Profile(val profile: ProfileView) : ServerMessage

    @Serializable
    @SerialName("Error")
    data class Error(val code: ErrorCode) : ServerMessage
}
