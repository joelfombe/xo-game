package com.game.xo_game.core.engine

class Board private constructor(private val cells: List<Mark?>) {

    val emptyCells: List<Int>
        get() = CELL_RANGE.filter { cells[it] == null }

    val isFull: Boolean
        get() = cells.none { it == null }

    val isEmpty: Boolean
        get() = cells.all { it == null }

    operator fun get(cell: Int): Mark? {
        requireValidCell(cell)
        return cells[cell]
    }

    fun isEmptyAt(cell: Int): Boolean = get(cell) == null

    fun count(mark: Mark): Int = cells.count { it == mark }

    fun place(cell: Int, mark: Mark): Board {
        require(isEmptyAt(cell)) { "Cell $cell is already occupied" }
        return Board(cells.toMutableList().apply { set(cell, mark) })
    }

    fun winningLines(): List<WinLine> = WinLine.entries.filter { line ->
        val first = cells[line.cells.first()]
        first != null && line.cells.all { cells[it] == first }
    }

    fun winningMoves(mark: Mark): Set<Int> =
        emptyCells.filterTo(linkedSetOf()) { place(it, mark).winningLines().isNotEmpty() }

    fun toList(): List<Mark?> = cells.toList()

    override fun equals(other: Any?): Boolean = other is Board && cells == other.cells

    override fun hashCode(): Int = cells.hashCode()

    override fun toString(): String =
        cells.chunked(SIZE).joinToString("\n") { row -> row.joinToString("") { it?.name ?: "." } }

    companion object {
        const val SIZE = 3
        const val CELL_COUNT = SIZE * SIZE

        val CELL_RANGE: IntRange = 0 until CELL_COUNT

        val EMPTY: Board = Board(List(CELL_COUNT) { null })

        fun isValidCell(cell: Int): Boolean = cell in CELL_RANGE

        private fun requireValidCell(cell: Int) {
            require(isValidCell(cell)) { "Cell $cell is outside ${CELL_RANGE.first}..${CELL_RANGE.last}" }
        }
    }
}
