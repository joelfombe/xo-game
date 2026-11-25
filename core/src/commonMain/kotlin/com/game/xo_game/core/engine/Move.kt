package com.game.xo_game.core.engine

data class Move(val cell: Int, val mark: Mark) {
    init {
        require(Board.isValidCell(cell)) { "Cell $cell is outside the board" }
    }
}

enum class MoveError {
    CELL_OUT_OF_RANGE,
    CELL_OCCUPIED,
    GAME_OVER,
    NOT_YOUR_TURN,
}

sealed interface MoveResult {

    data class Accepted(val state: GameState) : MoveResult

    data class Rejected(val error: MoveError) : MoveResult
}

fun MoveResult.stateOrNull(): GameState? = (this as? MoveResult.Accepted)?.state
