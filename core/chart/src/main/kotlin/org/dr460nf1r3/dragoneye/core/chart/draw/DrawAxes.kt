package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors

private val GRID_WIDTH = 1.dp
private val LABEL_GAP = 6.dp
private const val QUARTER_TURN = 90f

/** The lines behind the data. Only the first axis with labels has them, because two grids are not readable. */
internal fun DrawScope.drawGrid(
    layout: PlotLayout,
    colors: ChartColors,
) {
    layout.axes.firstOrNull { it.ticks.isNotEmpty() }?.run {
        ticks.forEach { (value, _) -> drawGridLine(layout.frame.yOf(value, values.scale), layout.frame, colors) }
    }
}

internal fun DrawScope.drawGridLine(
    y: Float,
    frame: PlotFrame,
    colors: ChartColors,
) = drawLine(
    color = colors.grid,
    start = Offset(x = frame.area.left, y = y),
    end = Offset(x = frame.area.right, y = y),
    strokeWidth = GRID_WIDTH.toPx(),
)

/** The labels of the horizontal axis, which move with the data. */
internal fun DrawScope.drawPlaceLabels(
    layout: PlotLayout,
    colors: ChartColors,
) {
    val labelTop = layout.frame.area.bottom + layout.strip + LABEL_GAP.toPx()
    layout.timeLabels.forEach { (middle, label) ->
        drawText(label, colors.quietText, Offset(x = middle - label.size.width / 2, y = labelTop))
    }
}

internal fun DrawScope.drawValueLabels(
    layout: PlotLayout,
    colors: ChartColors,
) {
    val area = layout.frame.area
    layout.axes.forEach { axis ->
        axis.ticks.forEach { (value, label) ->
            val y = layout.frame.yOf(value, axis.values.scale) - label.size.height / 2
            val x = if (axis.isRight) area.right + LABEL_GAP.toPx() else area.left - LABEL_GAP.toPx() - label.size.width
            drawText(label, colors.quietText, Offset(x = x, y = y))
        }
        axis.title?.let { title -> drawTitle(title = title, isRight = axis.isRight, layout = layout, colors = colors) }
    }
}

/** The [title] of the places, in the line below their labels. */
internal fun DrawScope.drawPlaceTitle(
    title: TextLayoutResult,
    frame: PlotFrame,
    colors: ChartColors,
) {
    val top = frame.area.bottom + title.size.height + 2 * LABEL_GAP.toPx()
    drawText(title, colors.quietText, Offset(x = frame.area.center.x - title.size.width / 2, y = top))
}

private fun DrawScope.drawTitle(
    title: TextLayoutResult,
    isRight: Boolean,
    layout: PlotLayout,
    colors: ChartColors,
) {
    val height = title.size.height
    val center = Offset(x = if (isRight) size.width - height / 2 else height / 2f, y = layout.frame.area.center.y)
    drawUpright(title = title, center = center, turn = if (isRight) QUARTER_TURN else -QUARTER_TURN, colors = colors)
}

internal fun DrawScope.drawUpright(
    title: TextLayoutResult,
    center: Offset,
    colors: ChartColors,
    turn: Float = -QUARTER_TURN,
) {
    rotate(turn, center) {
        drawText(title, colors.quietText, center - Offset(x = title.size.width / 2f, y = title.size.height / 2f))
    }
}
