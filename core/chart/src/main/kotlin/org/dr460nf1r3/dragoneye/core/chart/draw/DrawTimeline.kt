package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineRow
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineState
import org.dr460nf1r3.dragoneye.core.chart.math.StateSpan
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueVisibility

// The share of a row that Grafana fills.
private const val ROW_SHARE = 0.85f
private const val MIN_CHARACTERS = 2
private const val ELLIPSIS = "\u2026"
private const val MARK_SHARE = 0.6f
private val GAP = 1.dp
private val PADDING = 4.dp
private val CORNER = 4.dp
private val MIN_WIDTH = 1.5.dp

/**
 * One block for each state, with its text if there is space.
 * Ported from public/app/core/components/TimelineChart/timeline.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun DrawScope.drawTimelineRow(
    row: TimelineRow,
    frame: PlotFrame,
    visibility: ValueVisibility,
    text: PlotText,
    colors: ChartColors,
) {
    val height = frame.area.height * ROW_SHARE
    row.spans.filter { it.end >= frame.window.first && it.start <= frame.window.last }.forEach { span ->
        val left = frame.xOf(maxOf(a = span.start, b = frame.window.first))
        val right = frame.xOf(minOf(a = span.end, b = frame.window.last)) - GAP.toPx()
        val block =
            Rect(
                left = left,
                top = frame.area.center.y - height / 2,
                right = maxOf(a = right, b = left + MIN_WIDTH.toPx()),
                bottom = frame.area.center.y + height / 2,
            )
        val corner = CornerRadius(minOf(a = CORNER.toPx(), b = block.width / 2))
        drawRoundRect(
            color = colors.colorOf(span.value.color),
            topLeft = block.topLeft,
            size = block.size,
            cornerRadius = corner,
        )
        drawState(span = span, block = block, visibility = visibility, text = text, colors = colors)
    }
}

private fun DrawScope.drawState(
    span: StateSpan<TimelineState>,
    block: Rect,
    visibility: ValueVisibility,
    text: PlotText,
    colors: ChartColors,
) {
    val content = colors.textOn(colors.colorOf(span.value.color))
    val padding = PADDING.toPx()
    val meaning = span.value.color as? ChartColor.Meaning
    val mark = if (meaning == null) 0f else text.lineHeight * MARK_SHARE
    val hasMark = meaning != null && block.width >= mark + 2 * padding
    if (hasMark) {
        val center = Offset(x = block.left + padding + mark / 2, y = block.center.y)
        drawSeverityMark(severity = meaning.severity, color = content, center = center, diameter = mark)
    }
    val start = block.left + padding + if (hasMark) mark + padding else 0f
    val label = text.measure(span.value.text, maxWidth = block.right - padding - start)
    val shortest = text.widthOf(span.value.text.take(MIN_CHARACTERS) + ELLIPSIS)
    val isFitting = !label.isLineEllipsized(0) || block.right - padding - start >= shortest
    val isShown =
        when (visibility) {
            ValueVisibility.AUTO -> isFitting
            ValueVisibility.ALWAYS -> block.right - start > padding
            ValueVisibility.NEVER -> false
        }
    if (isShown && span.value.text.isNotEmpty()) {
        drawText(label, content, Offset(x = start, y = block.center.y - label.size.height / 2))
    }
}
