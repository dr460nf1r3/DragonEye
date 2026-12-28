package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.event.EventActions
import org.dr460nf1r3.dragoneye.core.chart.event.eventsAt
import org.dr460nf1r3.dragoneye.core.chart.event.isIn
import org.dr460nf1r3.dragoneye.core.chart.event.within
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import java.time.Instant

/** Shows the events of a chart and starts a new annotation. */
@Stable
internal class EventControl(
    private val events: () -> List<ChartEvent>,
    private val actions: () -> EventActions?,
    private val cursor: ChartCursor,
) {
    private var marked by mutableStateOf<Marked?>(null)

    val isAddingAllowed: Boolean get() = actions()?.onAdd != null

    /** The time over which a finger moved the cursor. It is gone as soon as the cursor is at another place. */
    val range: LongRange? get() = marked?.takeIf { isAddingAllowed && it.cursor == cursor.time }?.range

    fun hasEventsIn(window: LongRange): Boolean = actions() != null && events().any { it.isIn(window) }

    fun mark(range: LongRange) {
        marked = cursor.time?.let { Marked(cursor = it, range = range) }
    }

    /** False if the user cannot add an annotation. */
    fun add(range: LongRange): Boolean {
        val onAdd = actions()?.onAdd ?: return false
        onAdd(Instant.ofEpochMilli(range.first), range.last.takeIf { it > range.first }?.let(Instant::ofEpochMilli))
        return true
    }

    /** False if no mark is near the [place]. */
    fun showAt(
        place: Offset,
        frame: PlotFrame,
        density: Density,
    ): Boolean = show(density.eventsAt(place, events(), frame))

    fun showAll(window: LongRange): Boolean = show(events().within(window))

    private fun show(shown: List<ChartEvent>): Boolean {
        val actions = actions()
        if (shown.isEmpty() || actions == null) return false
        actions.onShow(shown)
        return true
    }

    private data class Marked(
        val cursor: Long,
        val range: LongRange,
    )
}
