package com.game.xo_game.server

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

data class ServerTimings(
    val roomExpiry: Duration = 10.minutes,
    val reconnectGrace: Duration = 30.seconds,
    val nextGameDelay: Duration = 1800.milliseconds,
    val matchIntro: Duration = 3.seconds,
)
