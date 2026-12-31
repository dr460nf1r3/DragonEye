package org.dr460nf1r3.dragoneye.feature.dashboards.list

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.dashboard.model.RecentDashboard
import org.dr460nf1r3.dragoneye.core.kept.FeedReading
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.dashboards.open.RefusedStar
import java.time.Instant

/** The list from the server or from the phone, before the filter and the stars of the user. */
internal data class DashboardListReading(
    val list: FeedReading<List<DashboardSummary>>,
    /** The time of the saved results of each dashboard. Null while the server answers. */
    val saved: Map<String, Instant>? = null,
)

internal val DashboardListReading.isFromServer: Boolean
    get() = list.last != null && list.problem == null && !list.isLoading

internal fun DashboardListReading.toState(
    text: String,
    refusedStar: RefusedStar?,
    stars: Map<String, Boolean>,
    recent: List<RecentDashboard>,
): DashboardListState {
    val last = list.last
    val problem = list.problem
    return if (last != null) {
        val shown =
            last.value
                .map { it.copy(isStarred = stars[it.uid] ?: it.isStarred) }
                .filter { it.matches(text) }
        val isFiltered = text.isNotBlank()
        DashboardListState.Content(
            starred = shown.starredFirst(),
            folders = shown.inFolders(),
            recent = if (isFiltered) emptyList() else shown.openedLast(recent),
            isFiltered = isFiltered,
            isRefreshing = list.isLoading,
            problem = problem,
            time = DataTime(last.readAt, isOutdated = problem != null),
            saved = saved,
            refusedStar = refusedStar,
        )
    } else if (problem != null) {
        DashboardListState.Failed(problem)
    } else {
        DashboardListState.Loading
    }
}
