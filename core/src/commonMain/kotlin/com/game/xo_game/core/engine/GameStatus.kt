package com.game.xo_game.core.engine

sealed interface GameStatus {

    data class InProgress(val turn: Mark) : GameStatus

    data class Won(val winner: Mark, val lines: List<WinLine>) : GameStatus {
        init {
            require(lines.isNotEmpty()) { "A win needs at least one line" }
        }

        val winningCells: Set<Int>
            get() = lines.flatMapTo(linkedSetOf()) { it.cells }
    }

    data object Draw : GameStatus
}
