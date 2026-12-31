package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.dashboards.open.RefusedStar
import java.time.Instant

@Immutable
internal sealed interface DashboardListState {
    data object Loading : DashboardListState

    data object NoProfile : DashboardListState

    data class Failed(
        val error: StackError,
    ) : DashboardListState

    data class Content(
        val starred: List<DashboardSummary>,
        val folders: List<DashboardFolder>,
        /** The dashboards without a star that were open last. Empty during a search. */
        val recent: List<RecentItem> = emptyList(),
        /** True if the lists only have what matches the text of the user. */
        val isFiltered: Boolean,
        val isRefreshing: Boolean,
        /** Why the last refresh did not work. */
        val problem: StackError?,
        val time: DataTime,
        /** The time of the saved results of each dashboard. Null while the server answers. */
        val saved: Map<String, Instant>? = null,
        val refusedStar: RefusedStar? = null,
    ) : DashboardListState {
        /** True if there is a message above the dashboards. */
        val hasNotice: Boolean get() = problem != null || refusedStar != null

        val isEmpty: Boolean get() = starred.isEmpty() && folders.isEmpty()
    }
}
