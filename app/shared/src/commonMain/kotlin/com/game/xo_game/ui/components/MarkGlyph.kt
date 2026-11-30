package com.game.xo_game.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.ui.theme.XoTheme

private const val MarkViewport = 40f

@Composable
fun MarkGlyph(
    mark: Mark,
    modifier: Modifier = Modifier,
    color: Color = markColor(mark),
    strokeWidth: Float = 6.5f,
    progress: Float = 1f,
) {
    Canvas(modifier) {
        val unit = size.minDimension / MarkViewport
        val origin = Offset((size.width - MarkViewport * unit) / 2f, (size.height - MarkViewport * unit) / 2f)
        fun point(x: Float, y: Float) = Offset(origin.x + x * unit, origin.y + y * unit)
        val stroke = strokeWidth * unit
        val clamped = progress.coerceIn(0f, 1f)
        when (mark) {
            Mark.X -> {
                val first = (clamped * 2f).coerceAtMost(1f)
                val second = (clamped * 2f - 1f).coerceAtLeast(0f)
                if (first > 0f) {
                    val start = point(10f, 10f)
                    drawLine(color, start, start + (point(30f, 30f) - start) * first, stroke, StrokeCap.Round)
                }
                if (second > 0f) {
                    val start = point(30f, 10f)
                    drawLine(color, start, start + (point(10f, 30f) - start) * second, stroke, StrokeCap.Round)
                }
            }
            Mark.O -> if (clamped > 0f) {
                val radius = 12f * unit
                val center = point(20f, 20f)
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * clamped,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
    }
}

@Composable
fun markColor(mark: Mark): Color = when (mark) {
    Mark.X -> XoTheme.colors.markX
    Mark.O -> XoTheme.colors.markO
}
