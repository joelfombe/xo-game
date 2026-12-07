package com.game.xo_game.core.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardTest {

    @Test
    fun winningMovesListEveryCellThatCompletesALine() {
        val board = gameOf(0, 3, 1, 4).board
        assertEquals(setOf(2), board.winningMoves(Mark.X))
        assertEquals(setOf(5), board.winningMoves(Mark.O))
        assertEquals(emptySet(), Board.EMPTY.winningMoves(Mark.X))
    }

    @Test
    fun emptyBoardHasNineFreeCells() {
        val board = Board.EMPTY
        assertEquals((0..8).toList(), board.emptyCells)
        assertTrue(board.isEmpty)
        assertFalse(board.isFull)
        assertTrue(board.winningLines().isEmpty())
        Board.CELL_RANGE.forEach { assertNull(board[it]) }
    }

    @Test
    fun placeReturnsNewBoardAndKeepsOriginal() {
        val board = Board.EMPTY.place(4, Mark.X)
        assertEquals(Mark.X, board[4])
        assertNull(Board.EMPTY[4])
        assertEquals(1, board.count(Mark.X))
        assertEquals(0, board.count(Mark.O))
        assertFalse(board.emptyCells.contains(4))
    }

    @Test
    fun placingOnOccupiedCellFails() {
        val board = Board.EMPTY.place(0, Mark.X)
        assertFailsWith<IllegalArgumentException> { board.place(0, Mark.O) }
    }

    @Test
    fun cellsOutsideTheBoardAreRejected() {
        listOf(-1, 9, Int.MIN_VALUE, Int.MAX_VALUE).forEach { cell ->
            assertFalse(Board.isValidCell(cell))
            assertFailsWith<IllegalArgumentException> { Board.EMPTY[cell] }
            assertFailsWith<IllegalArgumentException> { Board.EMPTY.place(cell, Mark.X) }
        }
    }

    @Test
    fun everyLineIsDetectedForBothMarks() {
        Mark.entries.forEach { mark ->
            WinLine.entries.forEach { line ->
                val board = line.cells.fold(Board.EMPTY) { acc, cell -> acc.place(cell, mark) }
                assertEquals(listOf(line), board.winningLines(), "line $line for $mark")
            }
        }
    }

    @Test
    fun winLinesCoverAllRowsColumnsAndDiagonals() {
        assertEquals(8, WinLine.entries.size)
        assertEquals(8, WinLine.entries.map { it.cells.toSet() }.toSet().size)
        WinLine.entries.forEach { line ->
            assertEquals(3, line.cells.toSet().size)
            assertTrue(line.cells.all(Board::isValidCell))
        }
    }

    @Test
    fun mixedLineIsNotAWin() {
        val board = Board.EMPTY.place(0, Mark.X).place(1, Mark.X).place(2, Mark.O)
        assertTrue(board.winningLines().isEmpty())
    }

    @Test
    fun boardsWithSameCellsAreEqual() {
        val a = Board.EMPTY.place(0, Mark.X).place(4, Mark.O)
        val b = Board.EMPTY.place(4, Mark.O).place(0, Mark.X)
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertNotEquals(a, Board.EMPTY.place(0, Mark.O).place(4, Mark.X))
    }

    @Test
    fun toListExposesAllCells() {
        val board = Board.EMPTY.place(0, Mark.X)
        assertEquals(listOf(Mark.X) + List(8) { null }, board.toList())
    }

    @Test
    fun toStringRendersRows() {
        val board = Board.EMPTY.place(0, Mark.X).place(4, Mark.O).place(8, Mark.X)
        assertEquals("X..\n.O.\n..X", board.toString())
    }
}
