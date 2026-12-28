package org.dr460nf1r3.dragoneye.core.dashboard.model

import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange

public sealed interface PanelState {
    public data object Loading : PanelState

    /** The [range] is the period that was queried, which a relative time window does not tell. */
    public data class Ready(
        val data: PanelData,
        val range: TimeRange,
        /** The queries that run without the filters, because the app cannot read them. */
        val unfiltered: List<String> = emptyList(),
    ) : PanelState

    public data class Failed(
        val error: StackError,
    ) : PanelState
}
