package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Instant

/** The last results of a dashboard, which the app shows until the stack answers. */
@Serializable
public data class DashboardSnapshot(
    /** The time of the newest panel. */
    @Serializable(InstantSerializer::class)
    val takenAt: Instant,
    val resolved: ResolvedDashboard,
    /** The time that the user chose, which can be another one than that of the dashboard. */
    val window: TimeWindow,
    val range: TimeRange,
    val panels: Map<PanelKey, SnapshotPanel>,
    /** The panels whose result the phone must not or cannot keep. */
    val omitted: Map<PanelKey, Omission> = emptyMap(),
    val events: Map<PanelKey, List<ChartEvent>> = emptyMap(),
    /** What the [events] do not show, or show too much. */
    val eventNotices: List<EventNotice.Kept> = emptyList(),
) {
    public enum class Omission { TOO_LARGE, CONFIDENTIAL }
}
