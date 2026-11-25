package com.game.xo_game.core.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class GameStateTest {

    @Test
    fun xAlwaysStarts() {
        val state = GameState.start()
        assertEquals(Mark.X, state.turn)
        assertEquals(GameStatus.InProgress(Mark.X), state.status)
        assertTrue(state.moves.isEmpty())
        assertNull(state.lastMove)
        assertFalse(state.isOver)
        assertFalse(state.canUndo)
    }

    @Test
    fun turnsAlternate() {
        var state = GameState.start()
        listOf(0, 4, 8, 2).forEachIndexed { index, cell ->
            val expected = if (index % 2 == 0) Mark.X else Mark.O
            assertEquals(expected, state.turn)
            state = state.playOrFail(cell)
            assertEquals(Move(cell, expected), state.lastMove)
            assertEquals(expected, state.board[cell])
        }
        assertEquals(listOf(Move(0, Mark.X), Move(4, Mark.O), Move(8, Mark.X), Move(2, Mark.O)), state.moves)
    }

    @Test
    fun playingDoesNotMutateThePreviousState() {
        val before = GameState.start()
        val after = before.playOrFail(4)
        assertTrue(before.board.isEmpty)
        assertTrue(before.moves.isEmpty())
        assertEquals(Mark.X, after.board[4])
    }

    @Test
    fun occupiedCellIsRejected() {
        val state = gameOf(4)
        assertEquals(MoveResult.Rejected(MoveError.CELL_OCCUPIED), state.play(4))
    }

    @Test
    fun outOfRangeCellIsRejected() {
        listOf(-1, 9, 100, Int.MIN_VALUE).forEach { cell ->
            assertEquals(MoveResult.Rejected(MoveError.CELL_OUT_OF_RANGE), GameState.start().play(cell))
        }
    }

    @Test
    fun xWinsOnEveryLine() {
        WinLine.entries.forEach { line ->
            val others = (0..8).filterNot { it in line.cells }
            val oCells = others.take(2)
            val state = gameOf(line.cells[0], oCells[0], line.cells[1], oCells[1], line.cells[2])
            val status = assertIs<GameStatus.Won>(state.status, "line $line")
            assertEquals(Mark.X, status.winner)
            assertTrue(line in status.lines)
            assertTrue(state.isOver)
            assertNull(state.turn)
        }
    }

    @Test
    fun oCanWin() {
        val state = gameOf(0, 3, 1, 4, 8, 5)
        val status = assertIs<GameStatus.Won>(state.status)
        assertEquals(Mark.O, status.winner)
        assertEquals(listOf(WinLine.MIDDLE_ROW), status.lines)
        assertEquals(setOf(3, 4, 5), status.winningCells)
    }

    @Test
    fun drawWhenBoardIsFullWithoutLine() {
        val state = gameOf(0, 1, 2, 4, 3, 5, 7, 6, 8)
        assertEquals(GameStatus.Draw, state.status)
        assertTrue(state.board.isFull)
        assertTrue(state.isOver)
        assertNull(state.turn)
    }

    @Test
    fun winOnLastCellIsAWinNotADraw() {
        val state = gameOf(0, 1, 2, 4, 3, 5, 7, 8, 6)
        assertTrue(state.board.isFull)
        val status = assertIs<GameStatus.Won>(state.status)
        assertEquals(Mark.X, status.winner)
        assertEquals(listOf(WinLine.LEFT_COLUMN), status.lines)
    }

    @Test
    fun lastMoveCanCompleteTwoLines() {
        val state = gameOf(0, 3, 2, 5, 6, 7, 8, 1, 4)
        val status = assertIs<GameStatus.Won>(state.status)
        assertEquals(Mark.X, status.winner)
        assertEquals(setOf(WinLine.MAIN_DIAGONAL, WinLine.ANTI_DIAGONAL), status.lines.toSet())
        assertEquals(setOf(0, 2, 4, 6, 8), status.winningCells)
    }

    @Test
    fun noMovesAfterTheGameIsOver() {
        val won = gameOf(0, 3, 1, 4, 2)
        assertEquals(MoveResult.Rejected(MoveError.GAME_OVER), won.play(8))
        assertEquals(MoveResult.Rejected(MoveError.GAME_OVER), won.play(0))
        assertEquals(MoveResult.Rejected(MoveError.GAME_OVER), won.play(-1))
        val drawn = gameOf(0, 1, 2, 4, 3, 5, 7, 6, 8)
        assertEquals(MoveResult.Rejected(MoveError.GAME_OVER), drawn.play(0))
    }

    @Test
    fun undoRestoresThePreviousState() {
        val first = gameOf(4)
        val second = first.playOrFail(0)
        val undone = second.undo()!!
        assertSame(first, undone)
        assertEquals(Mark.O, undone.turn)
        assertNull(undone.board[0])
    }

    @Test
    fun undoReopensAFinishedGame() {
        val won = gameOf(0, 3, 1, 4, 2)
        val undone = won.undo()!!
        assertEquals(GameStatus.InProgress(Mark.X), undone.status)
        assertEquals(gameOf(0, 3, 1, 4), undone)
    }

    @Test
    fun undoOnInitialStateReturnsNull() {
        assertNull(GameState.start().undo())
    }

    @Test
    fun undoAllTheWayBackReachesStart() {
        var state: GameState? = gameOf(0, 1, 2, 4, 3, 5, 7, 6, 8)
        var steps = 0
        while (state!!.canUndo) {
            state = state.undo()
            steps++
        }
        assertEquals(9, steps)
        assertEquals(GameState.start(), state)
    }

    @Test
    fun replayBuildsTheSameState() {
        val cells = listOf(0, 4, 8, 2, 6)
        val replayed = assertIs<MoveResult.Accepted>(GameState.replay(cells)).state
        assertEquals(gameOf(*cells.toIntArray()), replayed)
        assertEquals(cells, replayed.moves.map { it.cell })
    }

    @Test
    fun replayStopsAtFirstInvalidMove() {
        assertEquals(MoveResult.Rejected(MoveError.CELL_OCCUPIED), GameState.replay(listOf(0, 0, 1)))
        assertEquals(MoveResult.Rejected(MoveError.CELL_OUT_OF_RANGE), GameState.replay(listOf(0, 9)))
        assertEquals(MoveResult.Rejected(MoveError.GAME_OVER), GameState.replay(listOf(0, 3, 1, 4, 2, 5)))
    }

    @Test
    fun replayOfNothingIsTheStart() {
        assertEquals(GameState.start(), GameState.replay(emptyList()).stateOrNull())
    }

    @Test
    fun stateOrNullOnRejectionIsNull() {
        assertNull(MoveResult.Rejected(MoveError.CELL_OCCUPIED).stateOrNull())
    }

    @Test
    fun everyReachableGameEndsConsistently() {
        var finished = 0
        fun explore(state: GameState) {
            val board = state.board
            val xCount = board.count(Mark.X)
            val oCount = board.count(Mark.O)
            assertTrue(xCount - oCount in 0..1, "invalid counts on\n$board")
            assertEquals(state.moves.size, xCount + oCount)
            when (val status = state.status) {
                is GameStatus.InProgress -> {
                    assertTrue(board.winningLines().isEmpty())
                    assertFalse(board.isFull)
                    board.emptyCells.forEach { explore(state.playOrFail(it)) }
                }
                is GameStatus.Won -> {
                    finished++
                    assertEquals(status.winner, state.lastMove?.mark)
                    assertTrue(status.lines.all { line -> line.cells.all { board[it] == status.winner } })
                    assertTrue(state.undo()!!.status is GameStatus.InProgress)
                }
                GameStatus.Draw -> {
                    finished++
                    assertTrue(board.isFull)
                    assertTrue(board.winningLines().isEmpty())
                }
            }
        }
        explore(GameState.start())
        assertEquals(255_168, finished)
    }

    @Test
    fun moveRequiresValidCell() {
        assertFailsWith<IllegalArgumentException> { Move(9, Mark.X) }
        assertFailsWith<IllegalArgumentException> { Move(-1, Mark.O) }
    }
}
