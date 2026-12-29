package org.dr460nf1r3.dragoneye.feature.history.timeline

import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import java.time.Instant

/** The answer to the current filter. */
internal sealed interface Timeline {
    data object Loading : Timeline

    data class Failed(
        val error: StackError,
    ) : Timeline

    data class Content(
        val entries: List<HistoryEntry>,
        /** When the first page was loaded. The duration of an alert that fires ends here. */
        val loadedAt: Instant,
        /** Where the next page starts. Null if there are no more entries. */
        val next: Long?,
        val isRefreshing: Boolean = false,
        val isLoadingMore: Boolean = false,
        /** Why the last refresh did not work. */
        val problem: StackError? = null,
        /** Why the next page did not load. */
        val moreProblem: StackError? = null,
    ) : Timeline {
        val time: DataTime
            get() = DataTime(loadedAt, isOutdated = problem != null)

        val isReadyForMore: Boolean
            get() = next != null && !isRefreshing && !isLoadingMore && moreProblem == null
    }
}
