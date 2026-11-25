package com.game.xo_game

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform