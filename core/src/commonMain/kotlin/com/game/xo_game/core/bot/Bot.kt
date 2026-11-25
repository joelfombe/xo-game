package com.game.xo_game.core.bot

import com.game.xo_game.core.engine.Board
import com.game.xo_game.core.engine.GameState
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.engine.WinLine
import kotlin.random.Random

enum class Difficulty {
    EASY,
    MEDIUM,
    IMPOSSIBLE,
}

fun interface Bot {
    fun chooseMove(state: GameState): Int
}

fun Difficulty.createBot(random: Random = Random.Default): Bot = when (this) {
    Difficulty.EASY -> RandomBot(random)
    Difficulty.MEDIUM -> MediumBot(random)
    Difficulty.IMPOSSIBLE -> ImpossibleBot(random)
}

class RandomBot(private val random: Random = Random.Default) : Bot {
    override fun chooseMove(state: GameState): Int {
        state.requireTurn()
        return state.board.emptyCells.random(random)
    }
}

class MediumBot(private val random: Random = Random.Default) : Bot {
    override fun chooseMove(state: GameState): Int {
        val mark = state.requireTurn()
        val board = state.board
        return board.completingCells(mark).randomOrNull(random)
            ?: board.completingCells(mark.opponent).randomOrNull(random)
            ?: board.emptyCells.random(random)
    }
}

class ImpossibleBot(private val random: Random = Random.Default) : Bot {
    override fun chooseMove(state: GameState): Int = optimalMoves(state).random(random)
}

internal fun GameState.requireTurn(): Mark = requireNotNull(turn) { "The game is already over" }

internal fun Board.completingCells(mark: Mark): List<Int> = emptyCells.filter { cell ->
    WinLine.entries.any { line ->
        cell in line.cells && line.cells.all { it == cell || this[it] == mark }
    }
}

internal fun optimalMoves(state: GameState): List<Int> {
    val mark = state.requireTurn()
    val memo = HashMap<Board, Int>()
    val scores = state.board.emptyCells.associateWith { cell ->
        -negamax(state.board.place(cell, mark), mark.opponent, memo)
    }
    val best = scores.values.max()
    return scores.filterValues { it == best }.keys.toList()
}

private fun negamax(board: Board, toMove: Mark, memo: MutableMap<Board, Int>): Int {
    memo[board]?.let { return it }
    val score = when {
        board.winningLines().isNotEmpty() -> -(board.emptyCells.size + 1)
        board.isFull -> 0
        else -> board.emptyCells.maxOf { cell -> -negamax(board.place(cell, toMove), toMove.opponent, memo) }
    }
    memo[board] = score
    return score
}
