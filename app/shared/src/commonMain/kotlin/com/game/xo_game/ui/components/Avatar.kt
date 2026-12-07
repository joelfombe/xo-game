package com.game.xo_game.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val FaceFraction = 0.57f
private const val FaceViewport = 32f

@Composable
fun Avatar(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    contentDescription: String? = null,
) {
    val semanticsModifier = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            role = Role.Image
        }
    } else {
        Modifier
    }
    Canvas(modifier.size(size).then(semanticsModifier)) {
        drawCircle(color)
        val faceSize = this.size.minDimension * FaceFraction
        val unit = faceSize / FaceViewport
        val origin = Offset((this.size.width - faceSize) / 2f, (this.size.height - faceSize) / 2f)
        fun point(x: Float, y: Float) = Offset(origin.x + x * unit, origin.y + y * unit)
        drawCircle(Color.White, radius = 2.4f * unit, center = point(11f, 13f))
        drawCircle(Color.White, radius = 2.4f * unit, center = point(21f, 13f))
        val smile = Path().apply {
            val start = point(10f, 20f)
            moveTo(start.x, start.y)
            val c1 = point(13f, 23f)
            val c2 = point(19f, 23f)
            val end = point(22f, 20f)
            cubicTo(c1.x, c1.y, c2.x, c2.y, end.x, end.y)
        }
        drawPath(smile, Color.White, style = Stroke(width = 2.6f * unit, cap = StrokeCap.Round))
    }
}
