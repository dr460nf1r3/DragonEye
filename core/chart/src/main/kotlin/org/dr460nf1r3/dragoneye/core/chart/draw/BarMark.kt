package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.toSize
import org.dr460nf1r3.dragoneye.core.chart.data.Bar
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

/** A bar at its place on the screen. The [label] is null if it has no space. */
internal data class BarMark(
    val bar: Bar,
    val area: Rect,
    val label: Label?,
    val state: State?,
) {
    /** The shape of the state that gives the bar its colour. It is inside the bar, or after its end and its label. */
    data class State(
        val severity: Severity,
        val center: Offset,
        val diameter: Float,
        val isInside: Boolean,
    ) {
        val area: Rect get() = Rect(center = center, radius = diameter / 2)
    }

    /** The value of the bar. It is after the end of the bar, or inside it. */
    data class Label(
        val text: TextLayoutResult,
        val place: Offset,
        val isInside: Boolean,
    ) {
        val area: Rect get() = Rect(place, text.size.toSize())
    }
}
