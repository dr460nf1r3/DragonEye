package org.dr460nf1r3.dragoneye.feature.history.timeline

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.feature.history.filter.HistoryFilter

@Immutable
internal sealed interface HistoryState {
    data object Loading : HistoryState

    data object NoProfile : HistoryState

    /** The profile has no relay, so there is no history. */
    data object NoRelay : HistoryState

    data class Open(
        val filter: HistoryFilter,
        val timeline: Timeline,
    ) : HistoryState
}
