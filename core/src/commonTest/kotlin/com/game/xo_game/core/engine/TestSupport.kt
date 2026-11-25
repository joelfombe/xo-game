package com.game.xo_game.core.engine

import kotlin.test.fail

fun GameState.playOrFail(cell: Int): GameState = when (val result = play(cell)) {
    is MoveResult.Accepted -> result.state
    is MoveResult.Rejected -> fail("Move $cell rejected with ${result.error} on\n$board")
}

fun gameOf(vararg cells: Int): GameState =
    cells.fold(GameState.start()) { state, cell -> state.playOrFail(cell) }
