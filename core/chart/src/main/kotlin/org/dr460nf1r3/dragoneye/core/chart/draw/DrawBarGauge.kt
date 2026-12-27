package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.DisplayMode

private const val UNLIT_ALPHA = 0.25f
private val CORNER = 6.dp
private val CELL = 10.dp
private val CELL_GAP = 2.dp

/** A bar grows from the bottom, or from the side where a line of text starts. */
internal fun DrawScope.drawBarGauge(
    bar: BarShape,
    share: Float,
    colors: ChartColors,
) {
    val corner = CornerRadius(CORNER.toPx())
    val end = share.coerceIn(minimumValue = 0f, maximumValue = 1f)
    if (bar.mode == DisplayMode.LCD) {
        drawCells(bar, end, colors)
    } else {
        drawRoundRect(colors.track, cornerRadius = corner)
        val filled = partOf(start = 0f, end = end, isVertical = bar.isVertical)
        val isGradient = bar.mode == DisplayMode.GRADIENT
        val brush = if (isGradient) gradientOf(bar, end, colors) else SolidColor(colors.colorOf(bar.color))
        drawRoundRect(brush = brush, topLeft = filled.topLeft, size = filled.size, cornerRadius = corner)
    }
}

private fun DrawScope.drawCells(
    bar: BarShape,
    share: Float,
    colors: ChartColors,
) {
    val length = if (bar.isVertical) size.height else size.width
    val count = (length / CELL.toPx()).toInt().coerceAtLeast(1)
    val gap = CELL_GAP.toPx() / length
    repeat(count) { index ->
        val start = index.toFloat() / count
        val cell = partOf(start = start, end = (index + 1f) / count - gap, isVertical = bar.isVertical)
        val isLit = start < share
        drawRoundRect(
            color = colorAt(start, bar, colors),
            topLeft = cell.topLeft,
            size = cell.size,
            cornerRadius = CornerRadius(CELL_GAP.toPx()),
            alpha = if (isLit) 1f else UNLIT_ALPHA,
        )
    }
}

private fun colorAt(
    share: Float,
    bar: BarShape,
    colors: ChartColors,
): Color =
    bar.ranges
        .lastOrNull { it.start <= share }
        ?.let { colors.colorOf(it.severity) }
        ?: colors.colorOf(bar.color)

// The colours of the thresholds that the value has passed. The middle between two of them is at the threshold.
private fun DrawScope.gradientOf(
    bar: BarShape,
    share: Float,
    colors: ChartColors,
): Brush {
    val passed = bar.ranges.filter { it.start <= share }
    val stops = passed.map { range -> colors.colorOf(range.severity) }
    return if (stops.size < 2) {
        SolidColor(stops.firstOrNull() ?: colors.colorOf(bar.color))
    } else {
        ShaderBrush(
            LinearGradientShader(
                from = pointAt(share = 0f, isVertical = bar.isVertical),
                to = pointAt(share = 1f, isVertical = bar.isVertical),
                colors = stops,
                colorStops = passed.map { it.start },
            ),
        )
    }
}

private fun DrawScope.pointAt(
    share: Float,
    isVertical: Boolean,
): Offset =
    when {
        isVertical -> Offset(x = 0f, y = size.height * (1 - share))
        layoutDirection == LayoutDirection.Rtl -> Offset(x = size.width * (1 - share), y = 0f)
        else -> Offset(x = size.width * share, y = 0f)
    }

private fun DrawScope.partOf(
    start: Float,
    end: Float,
    isVertical: Boolean,
): Rect {
    val from = pointAt(share = start, isVertical = isVertical)
    val to = pointAt(share = end, isVertical = isVertical)
    return if (isVertical) {
        Rect(left = 0f, top = to.y, right = size.width, bottom = from.y)
    } else {
        Rect(left = minOf(a = from.x, b = to.x), top = 0f, right = maxOf(a = from.x, b = to.x), bottom = size.height)
    }
}
