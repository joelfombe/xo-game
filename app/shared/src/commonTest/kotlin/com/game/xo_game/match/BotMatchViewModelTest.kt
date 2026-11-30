package com.game.xo_game.match

import com.game.xo_game.feedback.GameCue
import com.game.xo_game.core.bot.Bot
import com.game.xo_game.core.bot.Difficulty
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.engine.WinLine
import com.game.xo_game.core.player.PlayerProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class BotMatchViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val profile = PlayerProfile("Fox#4821", 0)
    private val thinkTime = 500.milliseconds..500.milliseconds

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun scriptedBot(vararg cells: Int): Bot {
        val queue = cells.toMutableList()
        return Bot { state ->
            val next = queue.first { state.board.isEmptyAt(it) }
            queue.remove(next)
            next
        }
    }

    private fun viewModel(
        mark: Mark = Mark.X,
        difficulty: Difficulty = Difficulty.MEDIUM,
        bot: Bot? = null,
    ) = if (bot == null) {
        BotMatchViewModel(profile, difficulty, mark, Random(7), thinkTime)
    } else {
        BotMatchViewModel(profile, difficulty, mark, Random(7), thinkTime, bot)
    }

    private fun TestScope.collectEvents(viewModel: BotMatchViewModel): MutableList<GameCue> {
        val events = mutableListOf<GameCue>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.cues.collect { events += it }
        }
        return events
    }

    @Test
    fun startsWithYourTurnWhenYouPlayX() = runTest(dispatcher) {
        val state = viewModel(Mark.X).state.value
        assertEquals(Turn.YOU, state.turn)
        assertEquals(Mark.X, state.you.mark)
        assertEquals(Mark.O, state.opponent.mark)
        assertEquals("vs Bot", state.title)
        assertEquals("Medium", state.subtitle)
        assertEquals("Fox#4821 (you)", state.you.name)
        assertTrue(state.cells.all { it == null })
        assertTrue(state.canResign)
        assertNull(state.result)
    }

    @Test
    fun botOpensAfterThinkingWhenYouPlayO() = runTest(dispatcher) {
        val viewModel = viewModel(Mark.O, bot = scriptedBot(4))
        assertEquals(Turn.OPPONENT, viewModel.state.value.turn)
        advanceTimeBy(499.milliseconds)
        assertTrue(viewModel.state.value.cells.all { it == null })
        advanceTimeBy(2.milliseconds)
        assertEquals(Mark.X, viewModel.state.value.cells[4])
        assertEquals(Turn.YOU, viewModel.state.value.turn)
    }

    @Test
    fun ignoresMovesOutsideYourTurn() = runTest(dispatcher) {
        val viewModel = viewModel(Mark.O, bot = scriptedBot(4))
        viewModel.play(0)
        assertTrue(viewModel.state.value.cells.all { it == null })
        advanceUntilIdle()
        viewModel.play(4)
        assertEquals(Mark.X, viewModel.state.value.cells[4])
        assertEquals(Turn.YOU, viewModel.state.value.turn)
    }

    @Test
    fun yourMoveIsShownAndTheBotReplies() = runTest(dispatcher) {
        val viewModel = viewModel(Mark.X, bot = scriptedBot(4))
        val events = collectEvents(viewModel)
        viewModel.play(0)
        assertEquals(Mark.X, viewModel.state.value.cells[0])
        assertEquals(Turn.OPPONENT, viewModel.state.value.turn)
        assertEquals(listOf<GameCue>(GameCue.Move(Mark.X, byYou = true)), events)
        advanceUntilIdle()
        assertEquals(Mark.O, viewModel.state.value.cells[4])
        assertEquals(GameCue.Move(Mark.O, byYou = false), events.last())
        assertEquals(
            listOf(MoveEntry(1, Mark.X, 0, byYou = true), MoveEntry(2, Mark.O, 4, byYou = false)),
            viewModel.state.value.moves,
        )
    }

    @Test
    fun winningEndsTheMatchWithTheLineHighlighted() = runTest(dispatcher) {
        val viewModel = viewModel(Mark.X, bot = scriptedBot(3, 4))
        val events = collectEvents(viewModel)
        listOf(0, 1, 2).forEach {
            viewModel.play(it)
            advanceUntilIdle()
        }
        val state = viewModel.state.value
        assertEquals(MatchResult(Outcome.WIN, ResultReason.Line(WinLine.TOP_ROW)), state.result)
        assertEquals(setOf(0, 1, 2), state.winningCells)
        assertEquals(Turn.NONE, state.turn)
        assertEquals(Tally(you = 1, draws = 0, opponent = 0), state.tally)
        assertEquals(false, state.canResign)
        assertEquals(GameCue.GameOver(Outcome.WIN), events.last())
        assertEquals(1, events.count { it is GameCue.GameOver })
    }

    @Test
    fun losingToTheBotIsReported() = runTest(dispatcher) {
        val viewModel = viewModel(Mark.X, bot = scriptedBot(0, 1, 2))
        val events = collectEvents(viewModel)
        listOf(3, 4, 8).forEach {
            viewModel.play(it)
            advanceUntilIdle()
        }
        val state = viewModel.state.value
        assertEquals(MatchResult(Outcome.LOSS, ResultReason.Line(WinLine.TOP_ROW)), state.result)
        assertEquals(Tally(you = 0, draws = 0, opponent = 1), state.tally)
        assertEquals(GameCue.GameOver(Outcome.LOSS), events.last())
    }

    @Test
    fun fullBoardIsADraw() = runTest(dispatcher) {
        val viewModel = viewModel(Mark.X, bot = scriptedBot(1, 4, 5, 6))
        listOf(0, 2, 3, 7, 8).forEach {
            viewModel.play(it)
            advanceUntilIdle()
        }
        val state = viewModel.state.value
        assertEquals(MatchResult(Outcome.DRAW, ResultReason.BoardFull), state.result)
        assertEquals(Tally(you = 0, draws = 1, opponent = 0), state.tally)
    }

    @Test
    fun movesAfterTheEndAreIgnored() = runTest(dispatcher) {
        val viewModel = viewModel(Mark.X, bot = scriptedBot(3, 4))
        listOf(0, 1, 2).forEach {
            viewModel.play(it)
            advanceUntilIdle()
        }
        val finished = viewModel.state.value
        viewModel.play(8)
        advanceUntilIdle()
        assertEquals(finished, viewModel.state.value)
    }

    @Test
    fun resignLosesTheGameAndStopsTheBot() = runTest(dispatcher) {
        val viewModel = viewModel(Mark.X, bot = scriptedBot(4, 8))
        val events = collectEvents(viewModel)
        viewModel.play(0)
        viewModel.resign()
        advanceUntilIdle()
        val state = viewModel.state.value
        assertEquals(MatchResult(Outcome.LOSS, ResultReason.Resignation), state.result)
        assertEquals(1, state.cells.count { it != null })
        assertEquals(GameCue.GameOver(Outcome.LOSS), events.last())
    }

    @Test
    fun leavingForfeitsAndCancelsThePendingBotMove() = runTest(dispatcher) {
        val viewModel = viewModel(Mark.O, bot = scriptedBot(4))
        viewModel.leave()
        advanceUntilIdle()
        val state = viewModel.state.value
        assertTrue(state.cells.all { it == null })
        assertEquals(Outcome.LOSS, state.result?.outcome)
        assertEquals(Turn.NONE, state.turn)
    }

    @Test
    fun rematchSwapsPiecesAndKeepsTheTally() = runTest(dispatcher) {
        val viewModel = viewModel(Mark.X, bot = scriptedBot(3, 4, 0))
        listOf(0, 1, 2).forEach {
            viewModel.play(it)
            advanceUntilIdle()
        }
        viewModel.rematch()
        val rematch = viewModel.state.value
        assertNull(rematch.result)
        assertEquals(Mark.O, rematch.you.mark)
        assertEquals(Mark.X, rematch.opponent.mark)
        assertEquals(Turn.OPPONENT, rematch.turn)
        assertTrue(rematch.cells.all { it == null })
        assertEquals(Tally(you = 1, draws = 0, opponent = 0), rematch.tally)
        advanceUntilIdle()
        assertEquals(Mark.X, viewModel.state.value.cells[0])
        viewModel.resign()
        assertEquals(Tally(you = 1, draws = 0, opponent = 1), viewModel.state.value.tally)
    }

    @Test
    fun rematchIsIgnoredWhileTheGameIsInProgress() = runTest(dispatcher) {
        val viewModel = viewModel(Mark.X, bot = scriptedBot(4))
        viewModel.play(0)
        advanceUntilIdle()
        val before = viewModel.state.value
        viewModel.rematch()
        assertEquals(before, viewModel.state.value)
    }

    @Test
    fun impossibleBotNeverLosesToAGreedyPlayer() = runTest(dispatcher) {
        listOf(Mark.X, Mark.O).forEach { mark ->
            val viewModel = viewModel(mark, Difficulty.IMPOSSIBLE)
            advanceUntilIdle()
            while (viewModel.state.value.result == null) {
                val cell = viewModel.state.value.cells.indexOfFirst { it == null }
                viewModel.play(cell)
                advanceUntilIdle()
            }
            val result = assertNotNull(viewModel.state.value.result)
            assertNotEquals(Outcome.WIN, result.outcome)
        }
    }
}
