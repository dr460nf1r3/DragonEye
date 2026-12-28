package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.XyStyle

// A pale point on a pale background needs an edge, also if the dashboard gives it none.
private val THINNEST_OUTLINE = 1.dp

internal fun XyStyle.outline(text: PlotText): Stroke =
    Stroke(text.pixels(maxOf(a = outlineWidth.dp, b = THINNEST_OUTLINE)))

internal fun XyStyle.stroke(text: PlotText): Stroke {
    val once = line.dashes.map { text.pixels(it.dp) }
    val dashes = if (once.size % 2 == 0) once else once + once
    return Stroke(
        width = text.pixels(lineWidth.dp),
        cap = if (line.isDotted) StrokeCap.Round else StrokeCap.Butt,
        join = StrokeJoin.Round,
        pathEffect = if (dashes.isEmpty()) null else PathEffect.dashPathEffect(dashes.toFloatArray()),
    )
}
