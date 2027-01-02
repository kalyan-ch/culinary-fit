package com.wb.culinaryfit.ui.today

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.wb.culinaryfit.ui.theme.AppColors
import java.text.NumberFormat

// The design's plate is drawn on a 390 × 290 board; everything here is in its units, scaled to fit.
private const val W = 390f
private const val H = 290f
private val CENTER = Offset(195f, 145f)
private const val FORK = "M12 62v46c0 13 4 21 10 25v95a5 5 0 0 0 10 0v-95c6-4 10-12 10-25V62a2.25 2.25 0 0 0-4.5 0v40a2 2 0 0 1-4 0" +
    "V62a2.25 2.25 0 0 0-4.5 0v40a2 2 0 0 1-4 0V62a2.25 2.25 0 0 0-4.5 0v40a2 2 0 0 1-4 0V62a2.25 2.25 0 0 0-4.5 0z"
private const val KNIFE = "M358 228V64c0-4 5-5 8-1 9 13 12 40 12 62 0 14-3 23-10 26v77a5 5 0 0 1-10 0z"

fun kcal(n: Int): String = NumberFormat.getIntegerInstance().format(n)

/**
 * Calories eaten as a filling plate: [AppColors.eaten] up to the budget, the error colour past it
 * (see [plateArcs]). Fork, knife and shadow are decoration; screen readers get one description.
 */
@Composable
fun Plate(eaten: Int, budget: Int, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    val overColor = MaterialTheme.colorScheme.error
    val fork = remember { PathParser().parsePathString(FORK).toPath() }
    val knife = remember { PathParser().parsePathString(KNIFE).toPath() }
    val arcs = plateArcs(eaten, budget)
    val over = (eaten - budget).coerceAtLeast(0)
    val description = "${kcal(eaten)} kilocalories eaten of ${kcal(budget)}" +
        if (over > 0) ", ${kcal(over)} over budget" else ""

    BoxWithConstraints(
        modifier.fillMaxWidth().aspectRatio(W / H).clearAndSetSemantics { contentDescription = description },
    ) {
        val k = maxWidth.value / W
        Canvas(Modifier.fillMaxSize()) {
            val scale = size.width / W
            withTransform({ scale(scale, scale, Offset.Zero) }) {
                drawPath(fork, colors.cutlery)
                drawPath(knife, colors.cutlery)
                drawCircle(colors.plateShadow, 138f, CENTER + Offset(0f, 4f))
                drawCircle(colors.plateRim, 138f, CENTER)
                drawCircle(colors.plateWell, 116f, CENTER)
                // The fill is a 40-wide ring centred at radius 96, so it spans 76 to 116.
                val ring = Stroke(width = 40f)
                val topLeft = CENTER - Offset(96f, 96f)
                if (arcs.eatenSweep > 0f) drawArc(colors.eaten, -90f, arcs.eatenSweep, false, topLeft, Size(192f, 192f), style = ring)
                if (arcs.overSweep > 0f) drawArc(overColor, -90f + arcs.overStart, arcs.overSweep, false, topLeft, Size(192f, 192f), style = ring)
                drawCircle(colors.plateCenter, 76f, CENTER)
            }
        }
        // The plate's centre sits at half the board's height, so Center aligns the text on it.
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(kcal(eaten), fontSize = (54 * k).sp, fontWeight = FontWeight.Bold, lineHeight = (56 * k).sp,
                color = MaterialTheme.colorScheme.onBackground)
            Text("kcal eaten", fontSize = (17 * k).sp, fontWeight = FontWeight.Medium)
            if (over > 0) {
                Text("${kcal(over)} over", fontSize = (17 * k).sp, fontWeight = FontWeight.Bold, color = overColor)
            } else {
                Text("of ${kcal(budget)}", fontSize = (16 * k).sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
