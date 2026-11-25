package com.game.xo_game.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object XoShapes {
    val Small = RoundedCornerShape(14.dp)
    val Button = RoundedCornerShape(16.dp)
    val Card = RoundedCornerShape(20.dp)
    val CardLarge = RoundedCornerShape(24.dp)
    val Sheet = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    val Dialog = RoundedCornerShape(32.dp)
    val Board = RoundedCornerShape(26.dp)
    val Cell = RoundedCornerShape(18.dp)
    val Pill = CircleShape
}

internal val XoMaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = XoShapes.Small,
    medium = XoShapes.Button,
    large = XoShapes.Card,
    extraLarge = XoShapes.Dialog,
)
