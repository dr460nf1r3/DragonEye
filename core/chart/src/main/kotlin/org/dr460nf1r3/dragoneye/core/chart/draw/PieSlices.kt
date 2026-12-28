package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.toSize
import org.dr460nf1r3.dragoneye.core.chart.data.PieItem
import org.dr460nf1r3.dragoneye.core.chart.data.texts
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Part

/** The [items] that have a slice, with the text of the [labels] where it fits. */
internal fun pieSlices(
    items: List<PieItem>,
    frame: PieFrame,
    labels: Set<Part>,
    measure: (List<String>) -> TextLayoutResult,
): List<PieSlice> =
    items.filter { it.share != null && it.share > 0 }.map { item ->
        val hasSpace = labels.isNotEmpty() && item.isWideEnough()
        val label = if (hasSpace) measure(item.texts(labels)) else null
        PieSlice(item = item, label = label?.takeIf { frame.holds(item, it.size.toSize()) })
    }
