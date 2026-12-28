package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.TextLayoutResult
import org.dr460nf1r3.dragoneye.core.chart.data.Bar

/** A bar at its place on the screen. The [label] is null if it has no space. */
internal data class BarMark(
    val bar: Bar,
    val area: Rect,
    val label: Label?,
) {
    /** The value of the bar. It is after the end of the bar, or inside it. */
    data class Label(
        val text: TextLayoutResult,
        val place: Offset,
        val isInside: Boolean,
    )
}
