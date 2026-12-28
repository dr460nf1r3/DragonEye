package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.toSize
import org.dr460nf1r3.dragoneye.core.chart.data.PieItem
import org.dr460nf1r3.dragoneye.core.chart.data.texts
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Part

private const val MARK_GAP_SHARE = 0.25f

/**
 * The [items] that have a slice, with the text of the [labels] and the mark of the state where they fit. The mark is
 * above the text. If there is only space for one of them, it is the mark, because the legend has the texts.
 */
internal fun pieSlices(
    items: List<PieItem>,
    frame: PieFrame,
    labels: Set<Part>,
    markSize: Float,
    measure: (List<String>) -> TextLayoutResult,
): List<PieSlice> =
    items.filter { it.share != null && it.share > 0 }.map { item ->
        val hasSpace = labels.isNotEmpty() && item.isWideEnough()
        val text = if (hasSpace) measure(item.texts(labels)) else null
        frame.sliceOf(item = item, text = text, markSize = markSize)
    }

private fun PieFrame.sliceOf(
    item: PieItem,
    text: TextLayoutResult?,
    markSize: Float,
): PieSlice {
    val severity = item.value.color.severity
    val mark = if (severity == null) Size.Zero else Size(width = markSize, height = markSize)
    val label = if (text == null) Size.Zero else text.size.toSize()
    val gap = if (severity == null || text == null) 0f else markSize * MARK_GAP_SHARE
    val height = mark.height + gap + label.height
    val hasBoth = holds(item, Size(width = maxOf(a = mark.width, b = label.width), height = height))
    val markCenter = if (hasBoth) Offset(x = 0f, y = (markSize - height) / 2) else Offset.Zero
    return PieSlice(
        item = item,
        label =
            text
                ?.takeIf { hasBoth }
                ?.let { PieSlice.Label(it, Offset(x = -label.width / 2, y = height / 2 - label.height)) },
        state =
            severity
                ?.takeIf { hasBoth || holds(item, mark) }
                ?.let { StateMark(severity = it, center = markCenter, diameter = markSize) },
    )
}
