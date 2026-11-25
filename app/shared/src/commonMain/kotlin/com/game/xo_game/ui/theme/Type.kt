package com.game.xo_game.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import xo_game.app.shared.generated.resources.Res
import xo_game.app.shared.generated.resources.fredoka_bold
import xo_game.app.shared.generated.resources.fredoka_medium
import xo_game.app.shared.generated.resources.fredoka_semibold
import xo_game.app.shared.generated.resources.nunito_bold
import xo_game.app.shared.generated.resources.nunito_extrabold
import xo_game.app.shared.generated.resources.nunito_regular
import xo_game.app.shared.generated.resources.nunito_semibold

@Composable
fun fredokaFontFamily(): FontFamily = FontFamily(
    Font(Res.font.fredoka_medium, FontWeight.Medium),
    Font(Res.font.fredoka_semibold, FontWeight.SemiBold),
    Font(Res.font.fredoka_bold, FontWeight.Bold),
)

@Composable
fun nunitoFontFamily(): FontFamily = FontFamily(
    Font(Res.font.nunito_regular, FontWeight.Normal),
    Font(Res.font.nunito_semibold, FontWeight.SemiBold),
    Font(Res.font.nunito_bold, FontWeight.Bold),
    Font(Res.font.nunito_extrabold, FontWeight.ExtraBold),
)

@Composable
internal fun xoTypography(): Typography {
    val fredoka = fredokaFontFamily()
    val nunito = nunitoFontFamily()

    fun heading(weight: FontWeight, size: Int, lineHeight: Double) = TextStyle(
        fontFamily = fredoka,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.em,
    )

    fun text(weight: FontWeight, size: Int, lineHeight: Double = 1.35) = TextStyle(
        fontFamily = nunito,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.em,
    )

    return Typography(
        displayLarge = heading(FontWeight.Bold, 46, 1.0),
        displayMedium = heading(FontWeight.Bold, 40, 1.0),
        displaySmall = heading(FontWeight.SemiBold, 34, 1.1),
        headlineLarge = heading(FontWeight.SemiBold, 30, 1.1),
        headlineMedium = heading(FontWeight.SemiBold, 28, 1.15),
        headlineSmall = heading(FontWeight.SemiBold, 22, 1.2),
        titleLarge = heading(FontWeight.SemiBold, 20, 1.2),
        titleMedium = heading(FontWeight.SemiBold, 18, 1.2),
        titleSmall = heading(FontWeight.SemiBold, 17, 1.2),
        bodyLarge = text(FontWeight.Normal, 16, 1.4),
        bodyMedium = text(FontWeight.Bold, 15),
        bodySmall = text(FontWeight.Normal, 13, 1.4),
        labelLarge = text(FontWeight.ExtraBold, 15),
        labelMedium = text(FontWeight.ExtraBold, 14),
        labelSmall = text(FontWeight.ExtraBold, 12),
    )
}
