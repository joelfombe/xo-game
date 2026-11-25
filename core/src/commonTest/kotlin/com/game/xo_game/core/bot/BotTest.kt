package com.game.xo_game.core.bot

import com.game.xo_game.core.engine.Board
import com.game.xo_game.core.engine.GameState
import com.game.xo_game.core.engine.GameStatus
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.engine.gameOf
import com.game.xo_game.core.engine.playOrFail
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class BotTest {

    private val seeds = 0 until 20

    @Test
    fun factoryCreatesTheRightBot() {
        assertIs<RandomBot>(Difficulty.EASY.createBot())
        assertIs<MediumBot>(Difficulty.MEDIUM.createBot())
        assertIs<ImpossibleBot>(Difficulty.IMPOSSIBLE.createBot())
    }

    @Test
    fun everyBotOnlyPlaysLegalMoves() {
        Difficulty.entries.forEach { difficulty ->
            seeds.forEach { seed ->
                val random = Random(seed)
                val bot = difficulty.createBot(random)
                var state = GameState.start()
                while (!state.isOver) {
                    val cell = if (state.turn == Mark.X) bot.chooseMove(state) else state.board.emptyCells.random(random)
                    assertTrue(cell in state.board.emptyCells, "$difficulty chose $cell on\n${state.board}")
                    state = state.playOrFail(cell)
                }
            }
        }
    }

    @Test
    fun everyBotRefusesFinishedGames() {
        val won = gameOf(0, 3, 1, 4, 2)
        val drawn = gameOf(0, 1, 2, 4, 3, 5, 7, 6, 8)
        Difficulty.entries.forEach { difficulty ->
            val bot = difficulty.createBot(Random(1))
            assertFailsWith<IllegalArgumentException> { bot.chooseMove(won) }
            assertFailsWith<IllegalArgumentException> { bot.chooseMove(drawn) }
        }
    }

    @Test
    fun everyBotTakesTheOnlyFreeCell() {
        val state = gameOf(0, 1, 2, 4, 3, 5, 7, 6)
        Difficulty.entries.forEach { difficulty ->
            assertEquals(8, difficulty.createBot(Random(3)).chooseMove(state))
        }
    }

    @Test
    fun easyBotVariesItsMoves() {
        val choices = seeds.map { RandomBot(Random(it)).chooseMove(GameState.start()) }.toSet()
        assertTrue(choices.size > 1)
    }

    @Test
    fun mediumCompletesItsOwnLine() {
        val state = gameOf(0, 3, 1, 4)
        seeds.forEach { assertEquals(2, MediumBot(Random(it)).chooseMove(state)) }
    }

    @Test
    fun mediumPrefersWinningOverBlocking() {
        val state = gameOf(0, 3, 1, 4, 8)
        seeds.forEach { assertEquals(5, MediumBot(Random(it)).chooseMove(state)) }
    }

    @Test
    fun mediumBlocksTheOpponent() {
        val state = gameOf(0, 4, 1)
        seeds.forEach { assertEquals(2, MediumBot(Random(it)).chooseMove(state)) }
    }

    @Test
    fun completingCellsFindsEveryFinishingMove() {
        val board = gameOf(0, 3, 4, 5, 6).board
        assertEquals(listOf(2, 8), board.completingCells(Mark.X))
        assertEquals(emptyList(), board.completingCells(Mark.O))
    }

    @Test
    fun impossibleWinsImmediatelyWhenItCan() {
        val state = gameOf(0, 3, 1, 4, 8)
        assertEquals(listOf(5), optimalMoves(state))
    }

    @Test
    fun impossiblePrefersTheFastestWin() {
        val state = gameOf(0, 1, 4, 2)
        assertEquals(listOf(8), optimalMoves(state))
    }

    @Test
    fun impossibleBlocksTheOpponent() {
        val state = gameOf(0, 4, 1)
        assertEquals(listOf(2), optimalMoves(state))
    }

    @Test
    fun impossibleAnswersCornerOpeningWithCenter() {
        listOf(0, 2, 6, 8).forEach { corner ->
            assertEquals(listOf(4), optimalMoves(gameOf(corner)))
        }
    }

    @Test
    fun impossibleNeverLosesAsX() {
        assertNeverLoses(Mark.X)
    }

    @Test
    fun impossibleNeverLosesAsO() {
        assertNeverLoses(Mark.O)
    }

    @Test
    fun impossibleAgainstItselfAlwaysDraws() {
        seeds.forEach { seed ->
            val bot = ImpossibleBot(Random(seed))
            var state = GameState.start()
            while (!state.isOver) state = state.playOrFail(bot.chooseMove(state))
            assertEquals(GameStatus.Draw, state.status, "seed $seed")
        }
    }

    @Test
    fun impossibleAlwaysBeatsEasyOrDraws() {
        seeds.forEach { seed ->
            val random = Random(seed)
            val impossible = ImpossibleBot(random)
            val easy = RandomBot(random)
            Mark.entries.forEach { botMark ->
                var state = GameState.start()
                while (!state.isOver) {
                    val bot = if (state.turn == botMark) impossible else easy
                    state = state.playOrFail(bot.chooseMove(state))
                }
                val status = state.status
                if (status is GameStatus.Won) assertEquals(botMark, status.winner)
            }
        }
    }

    @Test
    fun mediumIsNotPerfect() {
        val trap = gameOf(0, 4, 8)
        val mediumLosesSometimes = seeds.any { seed ->
            MediumBot(Random(seed)).chooseMove(trap) !in optimalMoves(trap)
        }
        assertTrue(mediumLosesSometimes)
    }

    private fun assertNeverLoses(botMark: Mark) {
        val visited = HashSet<Board>()
        fun explore(state: GameState) {
            if (!visited.add(state.board)) return
            when (val status = state.status) {
                is GameStatus.Won -> assertEquals(botMark, status.winner, "bot lost on\n${state.board}")
                GameStatus.Draw -> Unit
                is GameStatus.InProgress -> {
                    val cells = if (status.turn == botMark) optimalMoves(state) else state.board.emptyCells
                    assertTrue(cells.isNotEmpty())
                    cells.forEach { explore(state.playOrFail(it)) }
                }
            }
        }
        explore(GameState.start())
    }
}
