package org.dr460nf1r3.dragoneye.core.chart.panel

import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.math.ViewReach
import org.dr460nf1r3.dragoneye.core.chart.math.length
import org.dr460nf1r3.dragoneye.core.chart.math.placeAt
import org.dr460nf1r3.dragoneye.core.chart.math.windowAround

/**
 * The hold of the fingers on the place at the [focus] of the [frame], with their [spread] at this moment. Each window
 * comes from the grip and not from the window before it. No movement can thus get lost, and fingers that come back from
 * beyond a limit have the same place below them again.
 */
internal class ChartGrip(
    frame: PlotFrame,
    focus: Double,
    private val spread: Float,
) {
    private val place = frame.window.placeAt(focus)
    private val length = frame.window.length()
    private val margin = frame.margin

    /** One finger has no spread, so it only moves the window. */
    fun windowFor(
        focus: Double,
        spread: Float,
        reach: ViewReach,
    ): LongRange {
        val factor = if (this.spread > 0 && spread > 0) this.spread.toDouble() / spread else 1.0
        return windowAround(
            place = place,
            focus = focus,
            length = length * factor - 2 * margin,
            reach = reach,
            margin = margin,
        )
    }
}
