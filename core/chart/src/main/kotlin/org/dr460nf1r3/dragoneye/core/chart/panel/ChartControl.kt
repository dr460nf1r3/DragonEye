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
    val events: EventControl,
) {
    /** The commands that have something to do for this chart and this user. */
    val commands: List<ChartCommand>
        get() =
            ChartCommand.entries
                .filter { it != ChartCommand.SHOW_EVENTS || events.hasEventsIn(viewport().toWindow()) }
                .filter { it != ChartCommand.ADD_ANNOTATION || events.isAddingAllowed }

    /** Makes the time [factor] times shorter around the [focus], and then moves it by a [fraction] of its length. */
    fun transform(
        factor: Double,
        focus: Double,
        fraction: Double,
    ) {
        onViewportChange(pan(zoom(viewport(), factor, focus), fraction))
    }

    /** False if the command had nothing to do, so another part of the app can have the key. */
    fun perform(command: ChartCommand): Boolean =
        when (command) {
            ChartCommand.PREVIOUS_VALUE -> stepCursor(isLater = false)
            ChartCommand.NEXT_VALUE -> stepCursor(isLater = true)
            ChartCommand.EARLIER -> move(-PAN_STEP)
            ChartCommand.LATER -> move(PAN_STEP)
            ChartCommand.ZOOM_IN -> zoomBy(ZOOM_STEP)
            ChartCommand.ZOOM_OUT -> zoomBy(1 / ZOOM_STEP)
            ChartCommand.HIDE_CURSOR -> (cursor.time != null).also { cursor.hide() }
            ChartCommand.SHOW_EVENTS -> events.showAll(viewport().toWindow())
            ChartCommand.ADD_ANNOTATION -> events.add(time().let { it..it })
        }

    private fun stepCursor(isLater: Boolean): Boolean {
        cursor.step(isLater)
        return true
    }

    private fun move(fraction: Double): Boolean {
        transform(factor = 1.0, focus = MIDDLE, fraction = fraction)
        return true
    }

    private fun zoomBy(factor: Double): Boolean {
        transform(factor = factor, focus = focus(), fraction = 0.0)
        return true
    }

    private fun time(): Long = cursor.time ?: viewport().toWindow().run { first + (last - first) / 2 }

    // The time at the cursor is the one that the user looks at.
    private fun focus(): Double {
        val window = viewport().toWindow()
        return cursor.time?.let { (it - window.first).toDouble() / (window.last - window.first) } ?: MIDDLE
    }
}
