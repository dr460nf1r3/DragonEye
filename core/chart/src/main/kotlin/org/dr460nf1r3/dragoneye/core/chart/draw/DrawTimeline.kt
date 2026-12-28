package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineRow
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineState
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineStyle
import org.dr460nf1r3.dragoneye.core.chart.data.options
import org.dr460nf1r3.dragoneye.core.chart.math.StateSpan
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueAlignment
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueVisibility

private const val MIN_CHARACTERS = 2
private const val ELLIPSIS = "\u2026"
private const val OPAQUE = 100
private const val MARK_SHARE = 0.6f
private val GAP = 1.dp
private val PADDING = 4.dp
private val CORNER = 4.dp
private val MIN_WIDTH = 1.5.dp

/**
 * One block for each state or sample, with its text if there is space.
 * Ported from public/app/core/components/TimelineChart/timeline.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun DrawScope.drawTimelineRow(
    row: TimelineRow,
    frame: PlotFrame,
    style: TimelineStyle,
    text: PlotText,
    colors: ChartColors,
) {
    val height = frame.area.height * style.rowHeight.toFloat()
    val graph = row.field.options.graph
    row.spans.filter { it.end >= frame.window.first && it.start <= frame.window.last }.forEach { span ->
        val (left, right) = sidesOf(span, frame, style.columnWidth)
        val block =
            Rect(
                left = left,
                top = frame.area.center.y - height / 2,
                right = maxOf(a = right, b = left + MIN_WIDTH.toPx()),
                bottom = frame.area.center.y + height / 2,
            )
        val color = colors.colorOf(span.value.color)
        val line = graph?.lineWidth ?: 0
        val hasLine = line > 0
        val fill = colors.fillOf(mark = color, opacity = graph?.fillOpacity ?: OPAQUE, hasLine = hasLine)
        val corner = CornerRadius(minOf(a = CORNER.toPx(), b = block.width / 2))
        drawRoundRect(color = fill, topLeft = block.topLeft, size = block.size, cornerRadius = corner)
        if (hasLine) drawLineIn(block = block, color = color, corner = corner, width = line.dp.toPx())
        drawState(
            span = span,
            block = block.deflate(line.dp.toPx()),
            fill = fill,
            style = style,
            text = text,
            colors = colors,
        )
    }
}

// The part outside of the plot is cut off, so the text has its place in the visible part.
private fun DrawScope.sidesOf(
    span: StateSpan<TimelineState>,
    frame: PlotFrame,
    columnWidth: Double?,
): Pair<Float, Float> {
    val left = frame.xOf(span.start)
    val right = frame.xOf(span.end)
    val inset = if (columnWidth == null) 0f else (right - left) * (1 - columnWidth.toFloat()) / 2
    val gap = if (columnWidth == null) GAP.toPx() else 0f
    return (left + inset).coerceAtLeast(frame.area.left) to (right - inset).coerceAtMost(frame.area.right) - gap
}

private fun DrawScope.drawLineIn(
    block: Rect,
    color: Color,
    corner: CornerRadius,
    width: Float,
) {
    val visible = width.coerceAtMost(block.minDimension / 2)
    val middle = block.deflate(visible / 2)
    drawRoundRect(
        color = color,
        topLeft = middle.topLeft,
        size = middle.size,
        cornerRadius = corner,
        style = Stroke(visible),
    )
}

private fun DrawScope.drawState(
    span: StateSpan<TimelineState>,
    block: Rect,
    fill: Color,
    style: TimelineStyle,
    text: PlotText,
    colors: ChartColors,
) {
    val color = colors.textOn(fill)
    val padding = PADDING.toPx()
    val meaning = span.value.color as? ChartColor.Meaning
    val mark = if (meaning == null) 0f else text.lineHeight * MARK_SHARE
    val hasMark = meaning != null && block.width >= mark + 2 * padding
    val markSpace = if (hasMark) mark + padding else 0f
    val space = block.width - 2 * padding - markSpace
    val label = text.measure(span.value.text, maxWidth = space)
    val spare = (space - label.size.width).coerceAtLeast(0f)
    val left = block.left + padding + spare * style.valueAlignment.share()
    if (hasMark) {
        val center = Offset(x = left + mark / 2, y = block.center.y)
        drawSeverityMark(severity = meaning.severity, color = color, center = center, diameter = mark)
    }
    val shortest = text.widthOf(span.value.text.take(MIN_CHARACTERS) + ELLIPSIS)
    val isFitting = !label.isLineEllipsized(0) || space >= shortest
    val isShown = style.valueVisibility.allows(isFitting, hasSpace = space > 0)
    if (isShown && span.value.text.isNotEmpty()) {
        drawText(label, color, Offset(x = left + markSpace, y = block.center.y - label.size.height / 2))
    }
}

private fun ValueVisibility.allows(
    isFitting: Boolean,
    hasSpace: Boolean,
): Boolean =
    when (this) {
        ValueVisibility.AUTO -> isFitting
        ValueVisibility.ALWAYS -> hasSpace
        ValueVisibility.NEVER -> false
    }

private fun ValueAlignment.share(): Float =
    when (this) {
        ValueAlignment.LEFT -> 0f
        ValueAlignment.CENTER -> 1f / 2
        ValueAlignment.RIGHT -> 1f
    }
