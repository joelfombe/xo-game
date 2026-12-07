package com.game.xo_game.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.game.xo_game.i18n.tr
import com.game.xo_game.ui.theme.XoTheme

private val TrophyArt: ImageVector = ImageVector.Builder(
    name = "TrophyArt",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    val outline = SolidColor(Color(0xFFD9A200))
    addPath(
        pathData = addPathNodes("M8 21h8M12 17v4M7 4h10v5a5 5 0 0 1-10 0V4z"),
        fill = SolidColor(Color(0xFFFFE9A8)),
        stroke = outline,
        strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    )
    addPath(
        pathData = addPathNodes("M17 6h3v2a3 3 0 0 1-3 3M7 6H4v2a3 3 0 0 0 3 3"),
        stroke = outline,
        strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    )
}.build()

@Composable
fun Trophy(modifier: Modifier = Modifier, size: Dp = 64.dp) {
    Image(imageVector = TrophyArt, contentDescription = tr("Trophy"), modifier = modifier.size(size))
}

private data class ConfettiPiece(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val rotation: Float,
    val colorIndex: Int,
    val fromEnd: Boolean,
)

private val ConfettiPieces = listOf(
    ConfettiPiece(x = 30f, y = 18f, width = 10f, height = 18f, rotation = -20f, colorIndex = 0, fromEnd = false),
    ConfettiPiece(x = 74f, y = 46f, width = 8f, height = 8f, rotation = 0f, colorIndex = 1, fromEnd = false),
    ConfettiPiece(x = 44f, y = 24f, width = 10f, height = 18f, rotation = 25f, colorIndex = 2, fromEnd = true),
    ConfettiPiece(x = 86f, y = 70f, width = 9f, height = 9f, rotation = 0f, colorIndex = 3, fromEnd = true),
    ConfettiPiece(x = 46f, y = 92f, width = 8f, height = 14f, rotation = 35f, colorIndex = 4, fromEnd = false),
)

@Composable
fun Confetti(modifier: Modifier = Modifier) {
    val colors = XoTheme.colors
    val palette = listOf(colors.action, colors.markO, colors.avatars[3], colors.markX, colors.avatars[4])
    Canvas(modifier) {
        val unit = 1.dp.toPx()
        ConfettiPieces.forEach { piece ->
            val width = piece.width * unit
            val height = piece.height * unit
            val left = if (piece.fromEnd) size.width - piece.x * unit - width else piece.x * unit
            val topLeft = Offset(left, piece.y * unit)
            val corner = if (piece.width == piece.height) width / 2f else 3f * unit
            rotate(piece.rotation, pivot = Offset(left + width / 2f, topLeft.y + height / 2f)) {
                drawRoundRect(
                    color = palette[piece.colorIndex],
                    topLeft = topLeft,
                    size = Size(width, height),
                    cornerRadius = CornerRadius(corner),
                )
            }
        }
    }
}
