package com.game.xo_game.profile

import com.game.xo_game.core.bot.Difficulty
import com.game.xo_game.core.protocol.MatchOutcome
import com.russhwolf.settings.Settings

data class BotGame(val difficulty: Difficulty, val outcome: MatchOutcome, val endedAt: Long)

interface BotHistory {
    fun load(): List<BotGame>
    fun add(game: BotGame)
    fun clear()
}

class SettingsBotHistory(private val settings: Settings = Settings()) : BotHistory {

    override fun load(): List<BotGame> =
        settings.getString(KEY, "").split(';').mapNotNull { entry ->
            val parts = entry.split(',')
            if (parts.size != 3) return@mapNotNull null
            val difficulty = Difficulty.entries.firstOrNull { it.name == parts[0] } ?: return@mapNotNull null
            val outcome = MatchOutcome.entries.firstOrNull { it.name == parts[1] } ?: return@mapNotNull null
            val endedAt = parts[2].toLongOrNull() ?: return@mapNotNull null
            BotGame(difficulty, outcome, endedAt)
        }

    override fun add(game: BotGame) {
        val games = (listOf(game) + load()).take(MAX_GAMES)
        settings.putString(KEY, games.joinToString(";") { "${it.difficulty.name},${it.outcome.name},${it.endedAt}" })
    }

    override fun clear() {
        settings.remove(KEY)
    }

    private companion object {
        const val KEY = "history.bot"
        const val MAX_GAMES = 20
    }
}
