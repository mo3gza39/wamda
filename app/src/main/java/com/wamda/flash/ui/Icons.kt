package com.wamda.flash.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Line icons drawn for this app on a 24-unit grid, consistent stroke. */
object WIcons {
    private fun circle(cx: Float, cy: Float, r: Float) =
        "M${cx - r},$cy a$r,$r 0 1,0 ${2 * r},0 a$r,$r 0 1,0 ${-2 * r},0"

    private fun rrect(x: Float, y: Float, w: Float, h: Float, r: Float) =
        "M${x + r},$y h${w - 2 * r} a$r,$r 0 0 1 $r,$r v${h - 2 * r} a$r,$r 0 0 1 -$r,$r h${-(w - 2 * r)} a$r,$r 0 0 1 -$r,-$r v${-(h - 2 * r)} a$r,$r 0 0 1 $r,-$r z"

    private fun icon(name: String, stroke: Float, vararg d: String, filled: Boolean = false): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        d.forEach { p ->
            val nodes = PathParser().parsePathString(p).toNodes()
            if (filled) b.addPath(nodes, fill = SolidColor(Color.Black))
            else b.addPath(
                nodes, stroke = SolidColor(Color.Black), strokeLineWidth = stroke,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            )
        }
        return b.build()
    }

    val Torch = icon("torch", 1.7f, "M8 3h8l-1.5 6v11a1 1 0 0 1-1 1h-3a1 1 0 0 1-1-1V9z", "M9.5 9h5", circle(12f, 14f, 1f))
    val Bars = icon("bars", 1.8f, "M4 9v6M8 5v14M12 10v4M16 6v12M20 9v6")
    val Apps = icon("apps", 1.7f, rrect(4f, 4f, 6.5f, 6.5f, 2f), rrect(13.5f, 4f, 6.5f, 6.5f, 2f), rrect(4f, 13.5f, 6.5f, 6.5f, 2f), rrect(13.5f, 13.5f, 6.5f, 6.5f, 2f))
    val Sliders = icon("sliders", 1.7f, "M4 7h9M17 7h3M4 17h3M11 17h9", circle(15f, 7f, 2f), circle(9f, 17f, 2f))
    val Power = icon("power", 1.6f, "M12 3v8", "M7.05 6.3a8 8 0 1 0 9.9 0")
    val Phone = icon("phone", 1.8f, "M5 4h3l2 5-2.5 1.5a11 11 0 0 0 6 6L15 14l5 2v3a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2")
    val Bell = icon("bell", 1.8f, "M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9", "M10.3 21a1.94 1.94 0 0 0 3.4 0")
    val Play = icon("play", 0f, "M8 5.5v13a1 1 0 0 0 1.5.86l10.5-6.5a1 1 0 0 0 0-1.72L9.5 4.64A1 1 0 0 0 8 5.5", filled = true)
    val Stop = icon("stop", 0f, rrect(6f, 6f, 12f, 12f, 2f), filled = true)
    val Hand = icon(
        "hand", 1.8f, "M9 11V5.5a1.5 1.5 0 0 1 3 0V10", "M12 9.5a1.5 1.5 0 0 1 3 0V11",
        "M15 10.5a1.5 1.5 0 0 1 3 0V15a6 6 0 0 1-6 6h-.5a6 6 0 0 1-4.6-2.2L5 16.3a1.5 1.5 0 0 1 2.3-1.9L9 16",
    )
    val Search = icon("search", 1.8f, circle(11f, 11f, 7f), "m20 20-3.5-3.5")
    val Lock = icon("lock", 1.8f, rrect(5f, 10.5f, 14f, 10f, 2.5f), "M8.5 10.5V7.5a3.5 3.5 0 0 1 7 0v3", circle(12f, 15.5f, 0.6f))
    val Sun = icon(
        "sun", 1.8f, circle(12f, 12f, 4f),
        "M12 2.5v2M12 19.5v2M2.5 12h2M19.5 12h2M5.3 5.3l1.4 1.4M17.3 17.3l1.4 1.4M5.3 18.7l1.4-1.4M17.3 6.7l1.4-1.4",
    )
    val Out = icon("out", 1.8f, "M14 4h6v6", "M20 4l-9 9", "M18 14v4a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4")
    val Check = icon("check", 2f, circle(12f, 12f, 9f), "m8 12 3 3 5-6")
}
