package com.game.xo_game.network

import com.game.xo_game.core.protocol.Platform
import kotlinx.browser.window

internal actual val currentPlatform: Platform = Platform.WEB

internal actual fun defaultServerUrls(): List<String> {
    val scheme = if (window.location.protocol == "https:") "wss" else "ws"
    return listOf("$scheme://${window.location.hostname}:8081/ws")
}
