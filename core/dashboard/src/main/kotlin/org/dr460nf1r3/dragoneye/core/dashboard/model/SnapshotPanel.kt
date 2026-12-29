package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Instant

/** Each panel has a time and a range of its own, because the app does not query all of them together. */
@Serializable
public data class SnapshotPanel(
    val data: PanelData,
    val range: TimeRange,
    @Serializable(InstantSerializer::class)
    val readAt: Instant,
    /** The queries that ran without the filters. */
    val unfiltered: List<String> = emptyList(),
) {
    /** The state that the panel had when it was kept. */
    public fun toState(): PanelState.Ready =
        PanelState.Ready(data = data, range = range, readAt = readAt, unfiltered = unfiltered)
}
