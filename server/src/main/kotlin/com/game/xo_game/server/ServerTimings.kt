package com.game.xo_game.server

import com.game.xo_game.core.protocol.QUICK_MATCH_INTRO_MILLIS
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

data class ServerTimings(
    val roomExpiry: Duration = 10.minutes,
    val reconnectGrace: Duration = 30.seconds,
    val nextGameDelay: Duration = 1800.milliseconds,
    val emoteInterval: Duration = 1.seconds,
    val rematchWindow: Duration = 15.seconds,
    val matchIntro: Duration = QUICK_MATCH_INTRO_MILLIS.milliseconds,
)
