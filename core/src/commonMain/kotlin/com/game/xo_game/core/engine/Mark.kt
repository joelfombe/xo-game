package com.game.xo_game.core.engine

enum class Mark {
    X,
    O;

    val opponent: Mark
        get() = when (this) {
            X -> O
            O -> X
        }
}
