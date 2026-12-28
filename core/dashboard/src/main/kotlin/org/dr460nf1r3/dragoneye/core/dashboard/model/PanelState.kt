package org.dr460nf1r3.dragoneye.core.dashboard.model

import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Instant

public sealed interface PanelState {
    public data object Loading : PanelState

    /**
     * The [range] is the period that was queried, which a relative time window does not tell. The [data] is only equal
     * to itself, because each `StateFlow` on the main thread compares it, and that would read all of its values.
     */
    public data class Ready(
        val data: PanelData,
        val range: TimeRange,
        /** The time of the answer. */
        val readAt: Instant,
    ) : PanelState {
        override fun equals(other: Any?): Boolean =
            other is Ready && other.data === data && other.range == range && other.readAt == readAt

        override fun hashCode(): Int = System.identityHashCode(data)
    }

    public data class Failed(
        val error: StackError,
    ) : PanelState
}
