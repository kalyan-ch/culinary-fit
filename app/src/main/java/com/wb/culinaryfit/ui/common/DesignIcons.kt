package com.wb.culinaryfit.ui.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Icons drawn from the Today design's 24×24 SVG paths, so they match it exactly. */
object DesignIcons {

    private fun icon(name: String, filled: Boolean, width: Float = 2f, vararg paths: String) =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            paths.forEach { d ->
                val nodes = PathParser().parsePathString(d).toNodes()
                if (filled) addPath(nodes, fill = SolidColor(Color.Black))
                else addPath(nodes, stroke = SolidColor(Color.Black), strokeLineWidth = width,
                    strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }
        }.build()

    val Today = icon("today", true, paths = arrayOf("M12 3 3 10.8V21h6.5v-6h5v6H21V10.8z"))
    val Weight = icon("weight", false, paths = arrayOf(
        "M8 4h8a4 4 0 0 1 4 4v8a4 4 0 0 1-4 4H8a4 4 0 0 1-4-4V8a4 4 0 0 1 4-4z", "M8 10.5a5.5 5.5 0 0 1 8 0M12 12.5l1.5-3"))
    val Plan = icon("plan", false, paths = arrayOf("M9 6h11M9 12h11M9 18h11M4.5 6h.01M4.5 12h.01M4.5 18h.01"))
    val Person = icon("person", false, paths = arrayOf("M16 8a4 4 0 1 1-8 0a4 4 0 1 1 8 0", "M4.5 20a7.5 7.5 0 0 1 15 0"))
    val Add = icon("add", false, 2.8f, "M12 5v14M5 12h14")
    val Refresh = icon("refresh", false, paths = arrayOf("M20 12a8 8 0 1 1-2.4-5.7L20 8.5", "M20 4v4.5h-4.5"))
    val Settings = icon("settings", false, paths = arrayOf(
        "M4 7h9M19 7h1M4 17h1M11 17h9",
        "M18.6 7a2.6 2.6 0 1 1-5.2 0a2.6 2.6 0 1 1 5.2 0", "M10.6 17a2.6 2.6 0 1 1-5.2 0a2.6 2.6 0 1 1 5.2 0"))
}
