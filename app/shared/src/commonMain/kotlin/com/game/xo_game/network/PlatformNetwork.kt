package com.game.xo_game.network

import com.game.xo_game.core.protocol.Platform

internal expect val currentPlatform: Platform

internal expect fun defaultServerUrls(): List<String>

internal fun serverUrls(): List<String> =
    CONFIGURED_SERVER_URL.takeIf { it.isNotBlank() }?.let(::listOf) ?: defaultServerUrls()
