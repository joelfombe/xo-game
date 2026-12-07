package com.game.xo_game.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember

@Composable
fun XoTheme(dark: Boolean = false, content: @Composable () -> Unit) {
    val colors = if (dark) DarkXoColors else LightXoColors
    val colorScheme = remember(colors) { colors.toMaterialColorScheme() }
    SystemBarsEffect(dark)
    CompositionLocalProvider(LocalXoColors provides colors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = xoTypography(),
            shapes = XoMaterialShapes,
            content = content,
        )
    }
}

object XoTheme {
    val colors: XoColors
        @Composable
        @ReadOnlyComposable
        get() = LocalXoColors.current
}
