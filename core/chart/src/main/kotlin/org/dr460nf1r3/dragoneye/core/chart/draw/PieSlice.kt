package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextLayoutResult
import org.dr460nf1r3.dragoneye.core.chart.data.PieItem

/**
 * A slice as it is drawn. The [label] and the [state] are null if they have no space. Their places start at the middle
 * of the slice, because a selected slice grows.
 */
internal data class PieSlice(
    val item: PieItem,
    val label: Label?,
    val state: StateMark?,
) {
    data class Label(
        val text: TextLayoutResult,
        val place: Offset,
    )
}
