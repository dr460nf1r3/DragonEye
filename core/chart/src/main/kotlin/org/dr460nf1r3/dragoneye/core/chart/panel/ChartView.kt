package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.chart.event.EventActions
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

/** What a zoomable chart shows of its data, and what a screen reader says about it. */
@Immutable
internal data class ChartView(
    val axis: ViewAxis,
    val description: String,
    val region: Region,
    /** Null for a chart that cannot have any. */
    val events: StableList<ChartEvent>? = null,
    val actions: EventActions? = null,
    val onPoint: ((DataPoint) -> Unit)? = null,
)
