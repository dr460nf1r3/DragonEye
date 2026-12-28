package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** Gets what Grafana says about the dashboards each time that a part of the app has asked it. */
public interface DashboardObserver {
    /** All dashboards of the profile. */
    public suspend fun onDashboards(
        profile: ProfileId,
        dashboards: List<DashboardSummary>,
    )

    /** Grafana accepted the change of one star. */
    public suspend fun onStar(
        profile: ProfileId,
        uid: String,
        isStarred: Boolean,
    )
}
