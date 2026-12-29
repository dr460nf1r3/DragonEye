package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Gets what Grafana says about the dashboards each time that a part of the app has asked it. */
public interface DashboardObserver {
    /** All dashboards of the profile. */
    public suspend fun onDashboards(
        profile: Profile,
        dashboards: List<DashboardSummary>,
    )

    /** Grafana accepted the change of one star. */
    public suspend fun onStar(
        profile: Profile,
        uid: String,
        isStarred: Boolean,
    )

    /**
     * The user has no right to the dashboard with the [uid], or Grafana does not have it. The [uid] is null for the
     * list.
     */
    public suspend fun onRefusal(
        profile: Profile,
        uid: String?,
    ) {
    }
}
