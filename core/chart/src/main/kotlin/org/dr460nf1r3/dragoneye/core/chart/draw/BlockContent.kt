package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineState
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueAlignment
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueVisibility
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

private const val MIN_CHARACTERS = 2
private const val ELLIPSIS = "\u2026"
private val PADDING = 4.dp

/** The mark and the text of a [state] in the [area], if it has space for them. */
internal class BlockContent(
    private val state: TimelineState,
    area: Rect,
    private val style: TimelineStyle,
    private val text: PlotText,
) {
    private val padding = text.pixels(PADDING)
    val severity: Severity? = (state.color as? ChartColor.Meaning)?.severity
    private val diameter = if (severity == null) 0f else text.lineHeight * STATE_SHARE
    private val hasMark = severity != null && area.width >= diameter + 2 * padding
    private val markSpace = if (hasMark) diameter + padding else 0f
    private val space = area.width - 2 * padding - markSpace
    private val shown = if (space > 0 && state.text.isNotEmpty()) text.measure(state.text, maxWidth = space) else null
    private val left = area.left + padding + spareSpace() * style.valueAlignment.share()

    val mark: StateMark? =
        severity?.takeIf { hasMark }?.let { shape ->
            StateMark(
                severity = shape,
                center = Offset(x = left + diameter / 2, y = area.center.y),
                diameter = diameter,
            )
        }

    val label: TimelineBlock.Label? =
        shown?.takeIf(::isShown)?.let { label ->
            TimelineBlock.Label(
                text = label,
                place = Offset(x = left + markSpace, y = area.center.y - label.size.height / 2),
            )
        }

    private fun spareSpace(): Float = (space - (shown?.run { size.width } ?: 0)).coerceAtLeast(0f)

    private fun isShown(label: TextLayoutResult): Boolean =
        when (style.valueVisibility) {
            ValueVisibility.AUTO -> !label.isLineEllipsized(0) || space >= shortestWidth()
            ValueVisibility.ALWAYS -> true
            ValueVisibility.NEVER -> false
        }

    private fun shortestWidth(): Float = text.widthOf(state.text.take(MIN_CHARACTERS) + ELLIPSIS)

    private fun ValueAlignment.share(): Float =
        when (this) {
            ValueAlignment.LEFT -> 0f
            ValueAlignment.CENTER -> 1f / 2
            ValueAlignment.RIGHT -> 1f
        }
}
