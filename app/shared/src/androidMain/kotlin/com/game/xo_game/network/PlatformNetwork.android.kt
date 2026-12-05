package com.game.xo_game.network

import com.game.xo_game.core.protocol.Platform

internal actual val currentPlatform: Platform = Platform.ANDROID

internal actual fun defaultServerUrls(): List<String> = listOf("ws://127.0.0.1:8081/ws", "ws://10.0.2.2:8081/ws")
