package com.game.xo_game.core.engine

class GameState private constructor(
    val board: Board,
    val moves: List<Move>,
    private val previous: GameState?,
) {

    val status: GameStatus = statusOf(board)

    val turn: Mark?
        get() = (status as? GameStatus.InProgress)?.turn

    val isOver: Boolean
        get() = status !is GameStatus.InProgress

    val lastMove: Move?
        get() = moves.lastOrNull()

    val canUndo: Boolean
        get() = previous != null

    fun play(cell: Int): MoveResult {
        val mark = turn ?: return MoveResult.Rejected(MoveError.GAME_OVER)
        if (!Board.isValidCell(cell)) return MoveResult.Rejected(MoveError.CELL_OUT_OF_RANGE)
        if (!board.isEmptyAt(cell)) return MoveResult.Rejected(MoveError.CELL_OCCUPIED)
        return MoveResult.Accepted(
            GameState(
                board = board.place(cell, mark),
                moves = moves + Move(cell, mark),
                previous = this,
            )
        )
    }

    fun undo(): GameState? = previous

    override fun equals(other: Any?): Boolean = other is GameState && moves == other.moves

    override fun hashCode(): Int = moves.hashCode()

    override fun toString(): String = "GameState(status=$status, moves=${moves.map { it.cell }})"

    companion object {
        val FIRST_MARK: Mark = Mark.X

        private val INITIAL = GameState(board = Board.EMPTY, moves = emptyList(), previous = null)

        fun start(): GameState = INITIAL

        fun replay(cells: List<Int>): MoveResult =
            cells.fold<Int, MoveResult>(MoveResult.Accepted(INITIAL)) { result, cell ->
                when (result) {
                    is MoveResult.Accepted -> result.state.play(cell)
                    is MoveResult.Rejected -> return result
                }
            }

        private fun statusOf(board: Board): GameStatus {
            val lines = board.winningLines()
            if (lines.isNotEmpty()) {
                val winner = checkNotNull(board[lines.first().cells.first()])
                check(lines.all { board[it.cells.first()] == winner }) { "Both marks own a line:\n$board" }
                return GameStatus.Won(winner, lines)
            }
            if (board.isFull) return GameStatus.Draw
            val turn = if (board.count(FIRST_MARK) == board.count(FIRST_MARK.opponent)) FIRST_MARK else FIRST_MARK.opponent
            return GameStatus.InProgress(turn)
        }
    }
}
