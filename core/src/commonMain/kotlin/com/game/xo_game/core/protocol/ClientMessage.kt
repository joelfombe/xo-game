package com.game.xo_game.core.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface ClientMessage {

    @Serializable
    @SerialName("Hello")
    data class Hello(
        val token: String?,
        val name: String,
        val avatar: Int,
        val platform: Platform,
        val version: Int = PROTOCOL_VERSION,
    ) : ClientMessage

    @Serializable
    @SerialName("CreateRoom")
    data class CreateRoom(val settings: RoomSettings) : ClientMessage

    @Serializable
    @SerialName("JoinRoom")
    data class JoinRoom(val code: String) : ClientMessage

    @Serializable
    @SerialName("QuickMatch")
    data object QuickMatch : ClientMessage

    @Serializable
    @SerialName("CancelQueue")
    data object CancelQueue : ClientMessage

    @Serializable
    @SerialName("StartMatch")
    data object StartMatch : ClientMessage

    @Serializable
    @SerialName("Move")
    data class Move(val cell: Int) : ClientMessage

    @Serializable
    @SerialName("Resign")
    data object Resign : ClientMessage

    @Serializable
    @SerialName("Rematch")
    data class Rematch(val accept: Boolean) : ClientMessage

    @Serializable
    @SerialName("Emote")
    data class Emote(val emote: Reaction) : ClientMessage

    @Serializable
    @SerialName("GetProfile")
    data object GetProfile : ClientMessage

    @Serializable
    @SerialName("Leave")
    data object Leave : ClientMessage
}
