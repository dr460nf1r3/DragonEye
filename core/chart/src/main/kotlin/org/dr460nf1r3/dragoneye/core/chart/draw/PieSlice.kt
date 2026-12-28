package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.TextLayoutResult
import org.dr460nf1r3.dragoneye.core.chart.data.PieItem
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

/**
 * A slice as it is drawn. The [label] and the [state] are null if they have no space. Their places start at the middle
 * of the slice, because a selected slice grows.
 */
internal data class PieSlice(
    val item: PieItem,
    val label: Label?,
    val state: State?,
) {
    data class Label(
        val text: TextLayoutResult,
        val place: Offset,
    )

    /** The [shape] of the state that gives the slice its colour. */
    data class State(
        val severity: Severity,
        val shape: Path,
    )
}
