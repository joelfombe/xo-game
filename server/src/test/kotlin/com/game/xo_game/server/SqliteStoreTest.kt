package com.game.xo_game.server

import com.game.xo_game.core.protocol.MatchMode
import com.game.xo_game.core.protocol.MatchOutcome
import com.game.xo_game.core.protocol.Platform
import com.game.xo_game.core.protocol.PlayerInfo
import com.game.xo_game.core.series.Seat
import com.game.xo_game.core.series.SeriesLength
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SqliteStoreTest {
    private val file = File.createTempFile("xo-store", ".db")

    @AfterTest
    fun cleanUp() {
        file.delete()
    }

    @Test
    fun renamedGuestsKeepTheirNewName() {
        val fox = SqliteStore(file.path).use { store ->
            val created = assertNotNull(store.create("Fox#1234", 0))
            assertNotNull(store.update(created, "Hawk#5678", 4))
        }
        SqliteStore(file.path).use { store ->
            assertEquals(fox, store.findByToken(fox.token))
            assertEquals("Hawk#5678", fox.name)
        }
    }

    @Test
    fun guestsAndMatchesSurviveARestart() {
        val fox: Guest
        val owl: Guest
        SqliteStore(file.path, clock = { 42 }).use { store ->
            fox = assertNotNull(store.create("Fox#1234", 0))
            owl = assertNotNull(store.create("Fox#1234", 2))
            assertNotEquals(fox.name, owl.name)
            assertNull(store.create("", 0))
            val first = PlayerInfo(fox.id, fox.name, fox.avatar, Platform.WEB)
            val second = PlayerInfo(owl.id, owl.name, owl.avatar, Platform.ANDROID)
            store.record(MatchRecord("m1", MatchMode.ROOM, SeriesLength.BEST_OF_THREE, first, second, Seat.SECOND, 100))
            store.record(MatchRecord("m2", MatchMode.QUICK_MATCH, SeriesLength.SINGLE_GAME, second, first, null, 200))
        }
        SqliteStore(file.path).use { store ->
            assertEquals(fox, store.findByToken(fox.token))
            assertEquals(42, store.findByToken(owl.token)?.createdAt)
            val history = store.historyOf(fox.id)
            assertEquals(listOf("m1", "m2"), history.map { it.matchId })
            assertEquals(listOf(MatchOutcome.LOSS, MatchOutcome.DRAW), history.map { it.outcome })
            assertEquals(Platform.ANDROID, history.first().opponent.platform)
            assertEquals(SeriesLength.BEST_OF_THREE, history.first().length)
        }
    }
}
