package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.text.TextLayoutResult
import org.dr460nf1r3.dragoneye.core.chart.data.PieItem

/** A slice as it is drawn. The [label] is null if it has no space. */
internal data class PieSlice(
    val item: PieItem,
    val label: TextLayoutResult?,
)
