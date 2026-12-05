package com.game.xo_game.profile

import com.game.xo_game.core.bot.Difficulty
import com.game.xo_game.core.protocol.HistoryEntry
import com.game.xo_game.core.protocol.MatchMode
import com.game.xo_game.core.protocol.MatchOutcome
import com.game.xo_game.core.protocol.Platform
import com.game.xo_game.core.protocol.PlayerInfo
import com.game.xo_game.core.protocol.PlayerStats
import com.game.xo_game.core.protocol.ProfileView
import com.game.xo_game.core.series.SeriesLength
import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals

class ProfileHistoryTest {

    private val owl = PlayerInfo("o", "Owl#2222", 1, Platform.ANDROID)

    @Test
    fun onlineAndBotGamesAreMergedNewestFirst() {
        val view = ProfileView(
            stats = PlayerStats(games = 1, wins = 1),
            history = listOf(HistoryEntry("m", owl, MatchMode.ROOM, SeriesLength.BEST_OF_THREE, MatchOutcome.WIN, endedAt = 1_000)),
            joinedAt = 0,
            serverTime = 1_000 + 5 * 60_000,
        )
        val bot = listOf(BotGame(Difficulty.MEDIUM, MatchOutcome.DRAW, endedAt = 50_000 - 30_000))

        val rows = historyRows(view, bot, now = 50_000)

        assertEquals(listOf("Bot · Medium", "vs Owl#2222"), rows.map { it.title })
        assertEquals("vs Bot · Just now", rows[0].detail)
        assertEquals("Private room · Bo3 · Android · 5 min ago", rows[1].detail)
    }

    @Test
    fun botHistoryKeepsTheNewestGames() {
        val history = SettingsBotHistory(MapSettings())
        repeat(25) { history.add(BotGame(Difficulty.EASY, MatchOutcome.WIN, it.toLong())) }
        val games = history.load()
        assertEquals(20, games.size)
        assertEquals(24, games.first().endedAt)
        history.clear()
        assertEquals(emptyList(), history.load())
    }

    @Test
    fun timeAgoUsesFriendlyUnits() {
        assertEquals(
            listOf("Just now", "2 min ago", "3 h ago", "Yesterday", "4 days ago"),
            listOf(10_000L, 120_000L, 3 * 3_600_000L, 30 * 3_600_000L, 4 * 86_400_000L).map(::timeAgo),
        )
    }
}
