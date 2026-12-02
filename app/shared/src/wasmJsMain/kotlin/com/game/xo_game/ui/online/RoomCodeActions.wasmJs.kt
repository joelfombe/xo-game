package com.game.xo_game.ui.online

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.coroutines.await
import kotlin.js.Promise

private fun copyText(text: String): Unit = js("{ if (navigator.clipboard) navigator.clipboard.writeText(text).catch(() => {}); }")

private fun canShare(): Boolean = js("typeof navigator.share === 'function'")

private fun shareText(text: String): Unit = js("{ navigator.share({ text: text }).catch(() => {}); }")

private fun readText(): Promise<JsString> = js("navigator.clipboard ? navigator.clipboard.readText() : Promise.resolve('')")

@Composable
internal actual fun rememberRoomCodeActions(): RoomCodeActions = remember {
    RoomCodeActions(
        copy = ::copyText,
        share = { text -> if (canShare()) shareText(text) else copyText(text) },
        paste = { runCatching { readText().await<JsString>().toString() }.getOrNull() },
    )
}
