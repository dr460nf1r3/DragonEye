package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp

private val CORNER = 3.dp
private val LINE_WIDTH = 1.5.dp

/** All bars of a series as one path for their colour and one for the lines at their edges. */
internal class BarPaths(
    bars: List<Rect>,
    text: PlotText,
) {
    val fill = Path()
    val outline = Path()

    init {
        val corner = text.pixels(CORNER)
        val line = text.pixels(LINE_WIDTH)
        bars.forEach { bar -> add(bar = bar, corner = corner, line = minOf(a = line, b = bar.width / 2)) }
    }

    // The inner edge has the other direction, so it is a hole.
    private fun add(
        bar: Rect,
        corner: Float,
        line: Float,
    ) {
        val inner = bar.deflate(line)
        val middle = minOf(a = corner, b = bar.deflate(line / 2).minDimension / 2).coerceAtLeast(0f)
        fill.addRoundRect(bar.rounded(minOf(a = corner, b = bar.width / 2)))
        outline.addRoundRect(bar.rounded(middle + line / 2))
        if (inner.width > 0 && inner.height > 0) {
            outline.addRoundRect(inner.rounded((middle - line / 2).coerceAtLeast(0f)), Path.Direction.Clockwise)
        }
    }

    private fun Rect.rounded(radius: Float) = RoundRect(this, CornerRadius(radius))
}
