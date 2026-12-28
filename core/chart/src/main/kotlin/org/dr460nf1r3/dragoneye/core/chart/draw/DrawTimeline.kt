package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineRow
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineState
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineStyle
import org.dr460nf1r3.dragoneye.core.chart.data.options
import org.dr460nf1r3.dragoneye.core.chart.math.StateSpan
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors

private const val OPAQUE = 100
private val GAP = 1.dp
private val CORNER = 4.dp
private val MIN_WIDTH = 1.5.dp

// A thinner line does not show a block whose fill is close to the background.
private val VISIBLE_LINE = 2.dp

/**
 * One block for each state or sample in the frame, with its text if there is space.
 * Ported from public/app/core/components/TimelineChart/timeline.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun blocksOf(
    row: TimelineRow,
    frame: PlotFrame,
    style: TimelineStyle,
    text: PlotText,
    colors: ChartColors,
): List<TimelineBlock> {
    val height = frame.area.height * style.rowHeight.toFloat()
    val graph = row.field.options.graph
    val lineWidth = text.pixels((graph?.lineWidth ?: 0).dp)
    return row.spans.filter { it.end >= frame.window.first && it.start <= frame.window.last }.map { span ->
        val (left, right) = sidesOf(span = span, frame = frame, columnWidth = style.columnWidth, gap = text.pixels(GAP))
        val area =
            Rect(
                left = left,
                top = frame.area.center.y - height / 2,
                right = maxOf(a = right, b = left + text.pixels(MIN_WIDTH)),
                bottom = frame.area.center.y + height / 2,
            )
        val color = colors.colorOf(span.value.color)
        val fill =
            colors.fillOf(
                mark = color,
                opacity = graph?.fillOpacity ?: OPAQUE,
                hasLine = lineWidth >= text.pixels(VISIBLE_LINE),
            )
        TimelineBlock(
            area = area,
            corner = CornerRadius(minOf(a = text.pixels(CORNER), b = area.width / 2)),
            fill = fill,
            line = if (lineWidth > 0) lineIn(area, color, lineWidth) else null,
            textColor = colors.textOn(fill),
            content = BlockContent(state = span.value, area = area.deflate(lineWidth), style = style, text = text),
        )
    }
}

internal fun DrawScope.drawTimelineBlock(block: TimelineBlock) {
    drawRoundRect(
        color = block.fill,
        topLeft = block.area.topLeft,
        size = block.area.size,
        cornerRadius = block.corner,
    )
    block.line?.let { line ->
        drawRoundRect(
            color = line.color,
            topLeft = line.area.topLeft,
            size = line.area.size,
            cornerRadius = block.corner,
            style = line.stroke,
        )
    }
    block.content.mark?.let { drawStateMark(it, block.textColor) }
    block.content.label?.let { label -> drawText(label.text, block.textColor, label.place) }
}

// The part outside of the plot is cut off, so the text has its place in the visible part.
private fun sidesOf(
    span: StateSpan<TimelineState>,
    frame: PlotFrame,
    columnWidth: Double?,
    gap: Float,
): Pair<Float, Float> {
    val left = frame.xOf(span.start)
    val right = frame.xOf(span.end)
    val inset = if (columnWidth == null) 0f else (right - left) * (1 - columnWidth.toFloat()) / 2
    val space = if (columnWidth == null) gap else 0f
    return (left + inset).coerceAtLeast(frame.area.left) to (right - inset).coerceAtMost(frame.area.right) - space
}

private fun lineIn(
    area: Rect,
    color: Color,
    width: Float,
): TimelineBlock.Line {
    val visible = width.coerceAtMost(area.minDimension / 2)
    return TimelineBlock.Line(area = area.deflate(visible / 2), color = color, stroke = Stroke(visible))
}
