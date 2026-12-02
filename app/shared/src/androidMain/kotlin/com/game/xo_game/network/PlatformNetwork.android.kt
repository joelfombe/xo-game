package com.game.xo_game.network

import com.game.xo_game.core.protocol.Platform

internal actual val currentPlatform: Platform = Platform.ANDROID

internal actual fun defaultServerUrl(): String = "ws://127.0.0.1:8081/ws"
