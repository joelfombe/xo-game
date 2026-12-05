package com.game.xo_game.server

import com.game.xo_game.core.protocol.ClientMessage
import com.game.xo_game.core.protocol.ErrorCode
import com.game.xo_game.core.protocol.Reaction
import com.game.xo_game.core.protocol.ServerMessage
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

class EmoteTest {

    @Test
    fun reactionsReachOnlyTheOpponentAtMostOncePerSecond() = runTest {
        val harness = ServerHarness(this)
        val fox = harness.connect("Fox")
        val owl = harness.connect("Owl")
        fox.send(ClientMessage.Emote(Reaction.GG))
        fox.expect(ServerMessage.Error(ErrorCode.NOT_PLAYING))

        fox.send(ClientMessage.QuickMatch)
        owl.send(ClientMessage.QuickMatch)
        fox.drain()
        owl.drain()

        fox.send(ClientMessage.Emote(Reaction.WOW))
        fox.send(ClientMessage.Emote(Reaction.HAHA))
        owl.expect(ServerMessage.EmoteReceived(Reaction.WOW))
        owl.expectNothing()
        fox.expectNothing()

        advanceTimeBy(1.seconds)
        fox.send(ClientMessage.Emote(Reaction.NICE))
        owl.expect(ServerMessage.EmoteReceived(Reaction.NICE))
    }
}
