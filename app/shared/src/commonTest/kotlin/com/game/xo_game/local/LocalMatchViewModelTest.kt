package com.game.xo_game.local

import com.game.xo_game.feedback.GameCue
import com.game.xo_game.match.Outcome
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.series.GameEndReason
import com.game.xo_game.core.series.MoveTimeLimit
import com.game.xo_game.core.series.Seat
import com.game.xo_game.core.series.SeriesLength
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class LocalMatchViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val nextGameDelay = 1000.milliseconds

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(
        player1PlaysX: Boolean = true,
        length: SeriesLength = SeriesLength.SINGLE_GAME,
        timeLimit: MoveTimeLimit = MoveTimeLimit.OFF,
    ) = LocalMatchViewModel(
        config = LocalMatchConfig("Ana", "Bruno", player1PlaysX, length, timeLimit, tabletop = true),
        random = Random(3),
        nextGameDelay = nextGameDelay,
    )

    private fun TestScope.collectEvents(viewModel: LocalMatchViewModel): MutableList<GameCue> {
        val events = mutableListOf<GameCue>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.cues.collect { events += it }
        }
        return events
    }

    private fun LocalMatchViewModel.playTopRowForX() = listOf(0, 3, 1, 4, 2).forEach(::play)

    @Test
    fun startsWithTheXPlayersTurn() = runTest(dispatcher) {
        val state = viewModel().state.value
        assertEquals(Seat.FIRST, state.turn)
        assertEquals("Ana", state.player1.name)
        assertEquals(Mark.X, state.player1.mark)
        assertEquals(Mark.O, state.player2.mark)
        assertTrue(state.tabletop)
        assertNull(state.secondsLeft)
        assertFalse(state.canUndo)
        assertFalse(state.canRestart)
    }

    @Test
    fun swappedSidesLetPlayerTwoStartAsX() = runTest(dispatcher) {
        val state = viewModel(player1PlaysX = false).state.value
        assertEquals(Seat.SECOND, state.turn)
        assertEquals(Mark.X, state.player2.mark)
    }

    @Test
    fun movesAlternateBetweenThePlayers() = runTest(dispatcher) {
        val viewModel = viewModel()
        val events = collectEvents(viewModel)
        viewModel.play(4)
        viewModel.play(0)
        val state = viewModel.state.value
        assertEquals(Seat.FIRST, state.turn)
        assertEquals(listOf(Seat.FIRST, Seat.SECOND), state.moves.map { it.seat })
        assertEquals(Mark.X, state.cells[4])
        assertEquals(Mark.O, state.cells[0])
        assertEquals(listOf<GameCue>(GameCue.Move(Mark.X, byYou = true), GameCue.Move(Mark.O, byYou = true)), events)
    }

    @Test
    fun occupiedCellsAreIgnored() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.play(4)
        viewModel.play(4)
        assertEquals(Seat.SECOND, viewModel.state.value.turn)
        assertEquals(1, viewModel.state.value.moves.size)
    }

    @Test
    fun aLineWinsASingleGameMatch() = runTest(dispatcher) {
        val viewModel = viewModel()
        val events = collectEvents(viewModel)
        viewModel.playTopRowForX()
        val state = viewModel.state.value
        assertTrue(state.matchOver)
        assertEquals(Seat.FIRST, state.matchWinner)
        assertEquals(1, state.player1.wins)
        assertEquals(setOf(0, 1, 2), state.winningCells)
        assertEquals(LocalGameResult(1, Seat.FIRST, GameEndReason.LINE), state.lastGame)
        assertNull(state.turn)
        assertEquals(GameCue.GameOver(Outcome.WIN), events.last())
    }

    @Test
    fun aSeriesMovesToTheNextGameWithSidesSwapped() = runTest(dispatcher) {
        val viewModel = viewModel(length = SeriesLength.BEST_OF_THREE)
        viewModel.playTopRowForX()
        val between = viewModel.state.value
        assertFalse(between.matchOver)
        assertEquals(LocalGameResult(1, Seat.FIRST, GameEndReason.LINE), between.lastGame)
        assertNull(between.turn)
        assertFalse(between.canUndo)

        advanceTimeBy(nextGameDelay + 1.milliseconds)
        val next = viewModel.state.value
        assertEquals(2, next.gameNumber)
        assertEquals(Mark.O, next.player1.mark)
        assertEquals(Seat.SECOND, next.turn)
        assertEquals(1, next.player1.wins)
        assertNull(next.lastGame)
        assertTrue(next.cells.all { it == null })
    }

    @Test
    fun aSeriesEndsOnceTheLeaderCannotBeCaught() = runTest(dispatcher) {
        val viewModel = viewModel(length = SeriesLength.BEST_OF_THREE)
        viewModel.playTopRowForX()
        advanceTimeBy(nextGameDelay + 1.milliseconds)
        listOf(3, 0, 4, 1, 8, 2).forEach(viewModel::play)
        val state = viewModel.state.value
        assertTrue(state.matchOver)
        assertEquals(Seat.FIRST, state.matchWinner)
        assertEquals(2, state.player1.wins)
        assertEquals(0, state.player2.wins)
    }

    @Test
    fun undoTakesBackTheLastMove() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.play(4)
        viewModel.play(0)
        assertTrue(viewModel.state.value.canUndo)
        viewModel.undo()
        val state = viewModel.state.value
        assertNull(state.cells[0])
        assertEquals(Mark.X, state.cells[4])
        assertEquals(Seat.SECOND, state.turn)
    }

    @Test
    fun undoIsUnavailableAfterTheMatchEnds() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.playTopRowForX()
        viewModel.undo()
        assertTrue(viewModel.state.value.matchOver)
        assertEquals(5, viewModel.state.value.moves.size)
    }

    @Test
    fun restartClearsTheCurrentGameOnly() = runTest(dispatcher) {
        val viewModel = viewModel(length = SeriesLength.BEST_OF_THREE)
        viewModel.playTopRowForX()
        advanceTimeBy(nextGameDelay + 1.milliseconds)
        viewModel.play(4)
        viewModel.restartGame()
        val state = viewModel.state.value
        assertTrue(state.cells.all { it == null })
        assertEquals(2, state.gameNumber)
        assertEquals(1, state.player1.wins)
        assertEquals(Seat.SECOND, state.turn)
        assertFalse(state.canUndo)
        assertFalse(state.canRestart)
    }

    @Test
    fun theTimerCountsDownAndWarnsAtFiveSeconds() = runTest(dispatcher) {
        val viewModel = viewModel(timeLimit = MoveTimeLimit.TEN_SECONDS)
        val events = collectEvents(viewModel)
        assertEquals(10, viewModel.state.value.secondsLeft)
        advanceTimeBy(5.seconds)
        runCurrent()
        assertEquals(5, viewModel.state.value.secondsLeft)
        assertEquals(listOf<GameCue>(GameCue.LowTime), events)
    }

    @Test
    fun theLastSecondsTick() = runTest(dispatcher) {
        val viewModel = viewModel(timeLimit = MoveTimeLimit.TEN_SECONDS)
        val events = collectEvents(viewModel)
        advanceTimeBy(7.seconds)
        runCurrent()
        assertEquals(listOf(GameCue.LowTime, GameCue.Tick, GameCue.Tick), events)
    }

    @Test
    fun aTimeoutPlaysARandomMoveForThePlayer() = runTest(dispatcher) {
        val viewModel = viewModel(timeLimit = MoveTimeLimit.TEN_SECONDS)
        val events = collectEvents(viewModel)
        advanceTimeBy(10.seconds)
        runCurrent()
        assertEquals(1, viewModel.state.value.cells.count { it == Mark.X })
        assertEquals(GameCue.Move(Mark.X, byYou = false), events.last())
    }

    @Test
    fun aMoveResetsTheTimer() = runTest(dispatcher) {
        val viewModel = viewModel(timeLimit = MoveTimeLimit.TEN_SECONDS)
        advanceTimeBy(4.seconds)
        runCurrent()
        viewModel.play(4)
        assertEquals(10, viewModel.state.value.secondsLeft)
    }

    @Test
    fun runningOutOfTimePlaysARandomMove() = runTest(dispatcher) {
        val viewModel = viewModel(timeLimit = MoveTimeLimit.TEN_SECONDS)
        advanceTimeBy(10.seconds)
        runCurrent()
        val state = viewModel.state.value
        assertEquals(1, state.cells.count { it == Mark.X })
        assertEquals(Seat.SECOND, state.turn)
        assertEquals(10, state.secondsLeft)
    }

    @Test
    fun twoTimeoutsInARowLoseTheGame() = runTest(dispatcher) {
        val viewModel = viewModel(timeLimit = MoveTimeLimit.TEN_SECONDS)
        advanceTimeBy(30.seconds)
        runCurrent()
        val state = viewModel.state.value
        assertTrue(state.matchOver)
        assertEquals(Seat.SECOND, state.matchWinner)
        assertEquals(GameEndReason.TIMEOUT, state.lastGame?.reason)
        assertNull(state.secondsLeft)
    }

    @Test
    fun playAgainSwapsSidesAndResetsTheScore() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.playTopRowForX()
        viewModel.playAgain()
        val state = viewModel.state.value
        assertFalse(state.matchOver)
        assertEquals(Mark.O, state.player1.mark)
        assertEquals(Seat.SECOND, state.turn)
        assertEquals(0, state.player1.wins)
        assertTrue(state.cells.all { it == null })
    }

    @Test
    fun playAgainIsIgnoredWhileTheMatchIsRunning() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.play(4)
        viewModel.playAgain()
        assertEquals(1, viewModel.state.value.moves.size)
    }

    @Test
    fun namesAreTrimmedAndFallBackWhenBlank() {
        assertEquals("Ana Maria", LocalPlayers.resolve("  Ana   Maria ", "Player 1"))
        assertEquals("Player 2", LocalPlayers.resolve("   ", "Player 2"))
        assertEquals(LocalPlayers.MAX_LENGTH, LocalPlayers.limit("A".repeat(30)).length)
    }

    @Test
    fun onlineOnlyTimeLimitsAreRejected() {
        assertFailsWith<IllegalArgumentException> {
            LocalMatchConfig("Ana", "Bruno", timeLimit = MoveTimeLimit.THIRTY_SECONDS)
        }
    }
}
