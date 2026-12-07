package com.game.xo_game.server

import com.game.xo_game.core.protocol.ClientMessage
import com.game.xo_game.core.protocol.MatchMode
import com.game.xo_game.core.protocol.MatchOutcome
import com.game.xo_game.core.protocol.Platform
import com.game.xo_game.core.protocol.PlayerInfo
import com.game.xo_game.core.protocol.PlayerStats
import com.game.xo_game.core.protocol.ServerMessage
import com.game.xo_game.core.series.Seat
import com.game.xo_game.core.series.SeriesLength
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ProfileTest {

    @Test
    fun aReturningGuestCanChangeNameAndAvatar() = runTest {
        val harness = ServerHarness(this)
        val fox = harness.connect("Fox#1111")
        fox.disconnect()
        val hawk = harness.connect("Hawk#2222", token = fox.welcome.token)
        assertEquals(fox.info.id, hawk.info.id)
        assertEquals("Hawk#2222", hawk.info.name)
    }

    @Test
    fun finishedMatchesShowUpInBothProfiles() = runTest {
        val harness = ServerHarness(this)
        val fox = harness.connect("Fox")
        val owl = harness.connect("Owl")
        repeat(2) {
            fox.send(ClientMessage.QuickMatch)
            owl.send(ClientMessage.QuickMatch)
            fox.send(ClientMessage.Leave)
            fox.drain()
            owl.drain()
        }

        owl.send(ClientMessage.GetProfile)
        val owlProfile = owl.expect<ServerMessage.Profile>().profile
        assertEquals(PlayerStats(games = 2, wins = 2, bestStreak = 2, currentStreak = 2), owlProfile.stats)
        assertEquals(fox.info, owlProfile.history.first().opponent)
        assertEquals(MatchMode.QUICK_MATCH, owlProfile.history.first().mode)

        fox.send(ClientMessage.GetProfile)
        val foxProfile = fox.expect<ServerMessage.Profile>().profile
        assertEquals(listOf(MatchOutcome.LOSS, MatchOutcome.LOSS), foxProfile.history.map { it.outcome })
        assertEquals(0, foxProfile.stats.winRate)
    }

    @Test
    fun streaksResetOnAnythingButAWin() {
        val record = { id: String, winner: Seat? ->
            MatchRecord(id, MatchMode.ROOM, SeriesLength.SINGLE_GAME, fox, owl, winner, id.toLong())
        }
        val first = Seat.FIRST
        val history = listOf(record("1", first), record("2", first), record("3", null), record("4", first))
            .mapNotNull { it.entryFor(fox.id) }
        assertEquals(PlayerStats(games = 4, wins = 3, draws = 1, bestStreak = 2, currentStreak = 1), statsOf(history))
        assertEquals(75, statsOf(history).winRate)
    }

    private val fox = PlayerInfo("f", "Fox#1111", 0, Platform.WEB)
    private val owl = PlayerInfo("o", "Owl#2222", 1, Platform.ANDROID)
}
