package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Stable
import org.dr460nf1r3.dragoneye.core.chart.math.pan
import org.dr460nf1r3.dragoneye.core.chart.math.toWindow
import org.dr460nf1r3.dragoneye.core.chart.math.zoom
import org.dr460nf1r3.dragoneye.core.model.TimeRange

private const val ZOOM_STEP = 2.0
private const val PAN_STEP = 0.5
private const val MIDDLE = 0.5

/** The visible time and the [cursor] of a chart. All ways to operate a chart end here. */
@Stable
internal class ChartControl(
    private val viewport: () -> TimeRange,
    private val onViewportChange: (TimeRange) -> Unit,
    val cursor: ChartCursor,
) {
    /** Makes the time [factor] times shorter around the [focus], and then moves it by a [fraction] of its length. */
    fun transform(
        factor: Double,
        focus: Double,
        fraction: Double,
    ) {
        onViewportChange(pan(zoom(viewport(), factor, focus), fraction))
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

    // The time at the cursor is the one that the user looks at.
    private fun focus(): Double {
        val window = viewport().toWindow()
        return cursor.time?.let { (it - window.first).toDouble() / (window.last - window.first) } ?: MIDDLE
    }
}
