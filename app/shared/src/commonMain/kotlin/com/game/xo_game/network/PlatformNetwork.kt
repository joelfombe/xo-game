package com.game.xo_game.network

import com.game.xo_game.core.protocol.Platform

internal expect val currentPlatform: Platform

internal expect fun defaultServerUrl(): String

internal fun serverUrl(): String = CONFIGURED_SERVER_URL.ifBlank { defaultServerUrl() }
