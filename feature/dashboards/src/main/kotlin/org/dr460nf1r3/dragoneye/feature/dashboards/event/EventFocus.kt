package org.dr460nf1r3.dragoneye.feature.dashboards.event

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.TimeRange

/** The only [panel] of a full screen. Its [zoom] is null while it has the time of the dashboard. */
internal data class EventFocus(
    val panel: PanelKey,
    val zoom: Flow<TimeRange?>,
)
