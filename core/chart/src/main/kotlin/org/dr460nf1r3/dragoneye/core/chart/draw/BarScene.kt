package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.DisplayMode

private val CORNER = 6.dp
private val CELL = 10.dp
private val CELL_GAP = 2.dp

/** All of a [bar] that does not depend on its value. */
internal class BarScene(
    val bar: BarShape,
    private val colors: ChartColors,
    scope: CacheDrawScope,
) {
    private val size: Size = scope.size
    private val isMirrored = scope.layoutDirection == LayoutDirection.Rtl
    private val cellGap = with(scope) { CELL_GAP.toPx() }
    val corner = CornerRadius(with(scope) { CORNER.toPx() })
    val cellCorner = CornerRadius(cellGap)
    val cells: List<Cell> = if (bar.mode == DisplayMode.LCD) cellsOf(with(scope) { CELL.toPx() }) else emptyList()

    private val color = SolidColor(colors.colorOf(bar.color))
    private val gradient =
        if (bar.mode == DisplayMode.GRADIENT) {
            PassedBrushes(bar.ranges, bar.color, colors) { shown, places ->
                ShaderBrush(
                    LinearGradientShader(from = pointAt(0f), to = pointAt(1f), colors = shown, colorStops = places),
                )
            }
        } else {
            null
        }

    fun brushAt(share: Float): Brush = gradient?.brushAt(share) ?: color

    /** A bar grows from the bottom, or from the side where a line of text starts. */
    fun partOf(
        start: Float,
        end: Float,
    ): Rect {
        val from = pointAt(start)
        val to = pointAt(end)
        return if (bar.isVertical) {
            Rect(left = 0f, top = to.y, right = size.width, bottom = from.y)
        } else {
            Rect(
                left = minOf(a = from.x, b = to.x),
                top = 0f,
                right = maxOf(a = from.x, b = to.x),
                bottom = size.height,
            )
        }
    }

    private fun pointAt(share: Float): Offset =
        when {
            bar.isVertical -> Offset(x = 0f, y = size.height * (1 - share))
            isMirrored -> Offset(x = size.width * (1 - share), y = 0f)
            else -> Offset(x = size.width * share, y = 0f)
        }

    private fun cellsOf(distance: Float): List<Cell> {
        val length = if (bar.isVertical) size.height else size.width
        val count = (length / distance).toInt().coerceAtLeast(1)
        return List(count) { index ->
            val start = index.toFloat() / count
            Cell(
                start = start,
                area = partOf(start = start, end = (index + 1f) / count - cellGap / length),
                color = colors.colorAt(start, bar.ranges, bar.color),
            )
        }
    }

    data class Cell(
        val start: Float,
        val area: Rect,
        val color: Color,
    )
}
