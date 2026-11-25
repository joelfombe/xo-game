package com.game.xo_game.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class XoColors(
    val markX: Color,
    val markO: Color,
    val markOText: Color,
    val action: Color,
    val actionShadow: Color,
    val text: Color,
    val textSecondary: Color,
    val background: Color,
    val surface: Color,
    val border: Color,
    val borderSoft: Color,
    val track: Color,
    val danger: Color,
    val dangerContainer: Color,
    val success: Color,
    val successContainer: Color,
    val winHighlight: Color,
    val selectedContainer: Color,
    val radioOutline: Color,
    val scrim: Color,
    val avatars: List<Color>,
)

val LightXoColors = XoColors(
    markX = Color(0xFF2F74D0),
    markO = Color(0xFF0FA3A8),
    markOText = Color(0xFF0B8A8E),
    action = Color(0xFFFFC531),
    actionShadow = Color(0xFFD9A200),
    text = Color(0xFF2E4A62),
    textSecondary = Color(0xFF5E7387),
    background = Color(0xFFF3F8FB),
    surface = Color(0xFFFFFFFF),
    border = Color(0xFFD6E2EC),
    borderSoft = Color(0xFFDCE6EE),
    track = Color(0xFFDCE6EE),
    danger = Color(0xFFB4432A),
    dangerContainer = Color(0xFFFDE6E0),
    success = Color(0xFF1C6B3F),
    successContainer = Color(0xFFDDF5E7),
    winHighlight = Color(0xFFFFF1C2),
    selectedContainer = Color(0xFFF1F6FD),
    radioOutline = Color(0xFFB8C7D4),
    scrim = Color(0x472E4A62),
    avatars = listOf(
        Color(0xFF2F74D0),
        Color(0xFF0FA3A8),
        Color(0xFFF2B200),
        Color(0xFFF26B4B),
        Color(0xFF8B6CEF),
    ),
)

internal val LocalXoColors = staticCompositionLocalOf { LightXoColors }

internal fun XoColors.toMaterialColorScheme(): ColorScheme = lightColorScheme(
    primary = markX,
    onPrimary = surface,
    primaryContainer = markX,
    onPrimaryContainer = surface,
    secondary = markO,
    onSecondary = surface,
    secondaryContainer = markO,
    onSecondaryContainer = surface,
    tertiary = action,
    onTertiary = text,
    tertiaryContainer = action,
    onTertiaryContainer = text,
    background = background,
    onBackground = text,
    surface = surface,
    onSurface = text,
    surfaceVariant = background,
    onSurfaceVariant = textSecondary,
    surfaceTint = surface,
    surfaceBright = surface,
    surfaceDim = background,
    surfaceContainerLowest = surface,
    surfaceContainerLow = surface,
    surfaceContainer = surface,
    surfaceContainerHigh = surface,
    surfaceContainerHighest = surface,
    inverseSurface = text,
    inverseOnSurface = surface,
    inversePrimary = action,
    error = danger,
    onError = surface,
    errorContainer = dangerContainer,
    onErrorContainer = danger,
    outline = border,
    outlineVariant = borderSoft,
    scrim = scrim,
)
