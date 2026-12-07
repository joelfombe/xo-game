package com.game.xo_game.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

object XoIcons {
    val ChevronUp: ImageVector = icon("ChevronUp", stroke = listOf("M6 15l6-6 6 6"), strokeWidth = 2.4f)
    val Back: ImageVector = icon("Back", stroke = listOf("M15 5l-7 7 7 7"), strokeWidth = 2.4f)
    val ChevronRight: ImageVector = icon("ChevronRight", stroke = listOf("M9 5l7 7-7 7"), strokeWidth = 2.4f)
    val More: ImageVector = icon("More", fill = listOf(circle(5f, 12f, 2f), circle(12f, 12f, 2f), circle(19f, 12f, 2f)))
    val Settings: ImageVector = icon(
        "Settings",
        stroke = listOf(
            "M4 6h10M18 6h2M4 12h4M12 12h8M4 18h12",
            circle(16f, 6f, 2f),
            circle(10f, 12f, 2f),
            circle(18f, 18f, 2f),
        ),
        strokeWidth = 2f,
    )
    val Dice: ImageVector = icon(
        "Dice",
        stroke = listOf("M7 3h10a4 4 0 0 1 4 4v10a4 4 0 0 1-4 4H7a4 4 0 0 1-4-4V7a4 4 0 0 1 4-4z"),
        fill = listOf(circle(8.5f, 8.5f, 1.2f), circle(15.5f, 15.5f, 1.2f), circle(12f, 12f, 1.2f)),
        strokeWidth = 2f,
    )
    val Play: ImageVector = icon("Play", stroke = listOf(circle(12f, 12f, 9f)), fill = listOf("M10 8.5l5 3.5-5 3.5z"))
    val Profile: ImageVector = icon("Profile", stroke = listOf(circle(12f, 8f, 4f), "M4 21c0-4 4-6 8-6s8 2 8 6"))
    val Phone: ImageVector = icon("Phone", stroke = listOf("M9 3h6a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H9a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z", "M11 18h2"))
    val Desktop: ImageVector = icon("Desktop", stroke = listOf("M5 4h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", "M8 20h8M12 16v4"))
    val WifiOff: ImageVector = icon(
        "WifiOff",
        stroke = listOf("M2 8.8a15 15 0 0 1 4.2-2.6M10 5.2a15 15 0 0 1 12 3.6M5 12.5a10 10 0 0 1 3.5-2M14.5 10.2a10 10 0 0 1 4.5 2.3M8.5 16a5 5 0 0 1 7 0M12 20h.01M3 3l18 18"),
        strokeWidth = 2.2f,
    )
    val Copy: ImageVector = icon(
        "Copy",
        stroke = listOf("M10 8h10a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H10a2 2 0 0 1-2-2V10a2 2 0 0 1 2-2z", "M16 8V5a1 1 0 0 0-1-1H5a1 1 0 0 0-1 1v10a1 1 0 0 0 1 1h3"),
        strokeWidth = 2.2f,
    )
    val Share: ImageVector = icon(
        "Share",
        stroke = listOf(circle(18f, 5f, 3f), circle(6f, 12f, 3f), circle(18f, 19f, 3f), "M8.6 13.5l6.8 4M15.4 6.5l-6.8 4"),
        strokeWidth = 2.2f,
    )
    val Clipboard: ImageVector = icon(
        "Clipboard",
        stroke = listOf("M8 4h8a2 2 0 0 1 2 2v13a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", "M9 4V3h6v1"),
        strokeWidth = 2.2f,
    )
    val Clock: ImageVector = icon("Clock", stroke = listOf(circle(12f, 12f, 9f), "M12 7v5l3 2"), strokeWidth = 2.4f)
    val Close: ImageVector = icon("Close", stroke = listOf("M6 6l12 12M18 6L6 18"), strokeWidth = 2.6f)
    val Check: ImageVector = icon("Check", stroke = listOf("M5 12.5l4.5 4.5L19 7.5"), strokeWidth = 2.6f)
    val Trophy: ImageVector = icon("Trophy", stroke = listOf("M8 21h8M12 17v4M7 4h10v5a5 5 0 0 1-10 0V4z", "M17 6h3v2a3 3 0 0 1-3 3M7 6H4v2a3 3 0 0 0 3 3"), strokeWidth = 1.8f)
    val Bot: ImageVector = icon("Bot", stroke = listOf("M5 9h14v10H5z", "M12 5v4M9 16h6"), fill = listOf(circle(9f, 13f, 1.1f), circle(15f, 13f, 1.1f)))
    val TwoPlayers: ImageVector = icon(
        "TwoPlayers",
        stroke = listOf(circle(9f, 8f, 3f), "M3 20c0-3 3-5 6-5s6 2 6 5M16 5a3 3 0 0 1 0 6M18 15c2 .6 3 2.4 3 5"),
    )
    val Plus: ImageVector = icon("Plus", stroke = listOf("M12 5v14M5 12h14"))
    val Swap: ImageVector = icon("Swap", stroke = listOf("M7 4v16M3 8l4-4 4 4M17 20V4M13 16l4 4 4-4"))
    val Undo: ImageVector = icon("Undo", stroke = listOf("M9 14L4 9l5-5", "M4 9h10a6 6 0 0 1 0 12h-3"))
    val Enter: ImageVector = icon("Enter", stroke = listOf("M10 7l5 5-5 5M15 12H3M15 4h4a1 1 0 0 1 1 1v14a1 1 0 0 1-1 1h-4"))

    private fun circle(cx: Float, cy: Float, r: Float): String =
        "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0z"

    private fun icon(
        name: String,
        stroke: List<String> = emptyList(),
        fill: List<String> = emptyList(),
        strokeWidth: Float = 2.2f,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        stroke.forEach { data ->
            addPath(
                pathData = addPathNodes(data),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        fill.forEach { data ->
            addPath(pathData = addPathNodes(data), fill = SolidColor(Color.Black))
        }
    }.build()
}
