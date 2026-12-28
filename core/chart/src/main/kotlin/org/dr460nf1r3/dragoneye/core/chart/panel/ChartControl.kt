package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Stable
import org.dr460nf1r3.dragoneye.core.chart.math.pan
import org.dr460nf1r3.dragoneye.core.chart.math.zoom

private const val ZOOM_STEP = 2.0
private const val PAN_STEP = 0.5
private const val MIDDLE = 0.5

/** The visible part of the axis and the [cursor] of a chart. All ways to operate a chart end here. */
@Stable
internal class ChartControl(
    private val axis: () -> ViewAxis,
    val cursor: ChartCursor,
    /** Gives the place on the axis for a cursor that is another thing, for example the number of a point. */
    private val placeOf: (Long) -> Long = { it },
) {
    /** Makes the window [factor] times shorter around the [focus], and then moves it by a [fraction] of its length. */
    fun transform(
        factor: Double,
        focus: Double,
        fraction: Double,
    ) {
        axis().run {
            show(pan(zoom(window = window, factor = factor, focus = focus, reach = reach), fraction, reach))
        }
    }

    /** False if the command had nothing to do, so another part of the app can have the key. */
    fun perform(command: ChartCommand): Boolean {
        when (command) {
            ChartCommand.PREVIOUS_VALUE -> cursor.step(isLater = false)
            ChartCommand.NEXT_VALUE -> cursor.step(isLater = true)
            ChartCommand.EARLIER -> transform(factor = 1.0, focus = MIDDLE, fraction = -PAN_STEP)
            ChartCommand.LATER -> transform(factor = 1.0, focus = MIDDLE, fraction = PAN_STEP)
            ChartCommand.ZOOM_IN -> transform(factor = ZOOM_STEP, focus = focus(), fraction = 0.0)
            ChartCommand.ZOOM_OUT -> transform(factor = 1 / ZOOM_STEP, focus = focus(), fraction = 0.0)
            ChartCommand.HIDE_CURSOR -> return (cursor.time != null).also { cursor.hide() }
        }
        return true
    }

    // The place of the cursor is the one that the user looks at.
    private fun focus(): Double {
        val window = axis().window
        return cursor.time?.let { (placeOf(it) - window.first).toDouble() / (window.last - window.first) } ?: MIDDLE
    }
}
