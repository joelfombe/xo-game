package com.game.xo_game.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect

private fun setPageBackground(color: String): Unit = js("{ document.body.style.background = color; }")

@Composable
internal actual fun SystemBarsEffect(dark: Boolean) {
    SideEffect { setPageBackground(if (dark) "#0F1B26" else "#F3F8FB") }
}
