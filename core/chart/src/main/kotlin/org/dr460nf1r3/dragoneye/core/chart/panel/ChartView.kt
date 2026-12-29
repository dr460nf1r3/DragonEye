package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.chart.event.EventActions
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

/** What a zoomable chart shows of its data, and what a screen reader says about it. */
@Immutable
internal data class ChartView(
    val viewport: TimeRange,
    val onViewportChange: (TimeRange) -> Unit,
    val description: String,
    val region: Region,
    val axis: ViewAxis = TimeViewAxis(viewport, onViewportChange, region),
    /** Only a time series and a state timeline have them. */
    val events: StableList<ChartEvent> = StableList(emptyList()),
    val actions: EventActions? = null,
    val onPoint: ((DataPoint) -> Unit)? = null,
)
