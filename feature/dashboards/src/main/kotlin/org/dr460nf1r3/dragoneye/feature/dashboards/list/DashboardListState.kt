package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.model.StackError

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
        /** True if the lists only have what matches the text of the user. */
        val isFiltered: Boolean,
        val isRefreshing: Boolean,
        /** Why the last refresh or the last star did not work. */
        val problem: StackError?,
    ) : DashboardListState {
        val isEmpty: Boolean get() = starred.isEmpty() && folders.isEmpty()
    }

    /** The stack is not reachable, and these are the dashboards that the phone has. */
    data class Offline(
        val error: StackError,
        val dashboards: List<KeptDashboard>,
        val isRefreshing: Boolean,
    ) : DashboardListState
}
