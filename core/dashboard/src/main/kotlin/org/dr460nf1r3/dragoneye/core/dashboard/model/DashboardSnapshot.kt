package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Instant

/** The last result of a dashboard, which the app shows when the stack is not reachable. */
@Serializable
public data class DashboardSnapshot(
    @Serializable(InstantSerializer::class)
    val takenAt: Instant,
    val resolved: ResolvedDashboard,
    val range: TimeRange,
    val panels: Map<PanelKey, PanelData>,
    val events: Map<PanelKey, List<ChartEvent>> = emptyMap(),
)
