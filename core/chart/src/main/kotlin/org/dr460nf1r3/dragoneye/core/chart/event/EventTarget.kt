package org.dr460nf1r3.dragoneye.core.chart.event

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.draw.eventStripHeight
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import kotlin.math.abs

private val HALF_TARGET = 24.dp

/** The events whose marks a finger at the [place] can mean. Marks that are close together all belong to it. */
internal fun Density.eventsAt(
    place: Offset,
    events: List<ChartEvent>,
    frame: PlotFrame,
): List<ChartEvent> {
    val visible = events.within(frame.window)
    val middle = frame.area.bottom + eventStripHeight(eventMarks(visible).within(frame.window)) / 2
    val reach = HALF_TARGET.toPx()
    return if (abs(place.y - middle) > reach) {
        emptyList()
    } else {
        visible.filter { event ->
            val times = event.times(frame.window)
            place.x in frame.xOf(times.first) - reach..frame.xOf(times.last) + reach
        }
    }
}
