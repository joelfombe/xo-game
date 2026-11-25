package com.game.xo_game.core.engine

enum class WinLine(val cells: List<Int>) {
    TOP_ROW(listOf(0, 1, 2)),
    MIDDLE_ROW(listOf(3, 4, 5)),
    BOTTOM_ROW(listOf(6, 7, 8)),
    LEFT_COLUMN(listOf(0, 3, 6)),
    CENTER_COLUMN(listOf(1, 4, 7)),
    RIGHT_COLUMN(listOf(2, 5, 8)),
    MAIN_DIAGONAL(listOf(0, 4, 8)),
    ANTI_DIAGONAL(listOf(2, 4, 6)),
}
