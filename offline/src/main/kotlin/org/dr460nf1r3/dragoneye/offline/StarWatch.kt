package org.dr460nf1r3.dragoneye.offline

import org.dr460nf1r3.dragoneye.core.dashboard.DashboardObserver
import org.dr460nf1r3.dragoneye.core.dashboard.kept.DASHBOARD_LIST
import org.dr460nf1r3.dragoneye.core.dashboard.kept.KEPT_DASHBOARD_LIST
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.kept.KeptStore
import org.dr460nf1r3.dragoneye.core.kept.OfflineStore
import org.dr460nf1r3.dragoneye.core.model.Profile
import javax.inject.Inject

/** Notes if a profile has a starred dashboard, so the refresh in the background can end with the last star. */
internal class StarWatch
    @Inject
    constructor(
        private val store: OfflineStore,
        private val kept: KeptStore,
    ) : DashboardObserver {
        override suspend fun onDashboards(
            profile: Profile,
            dashboards: List<DashboardSummary>,
        ) {
            note(profile, dashboards.any { it.isStarred })
        }

        /** The kept list can be the one from before the change, so the dashboard itself does not count. */
        override suspend fun onStar(
            profile: Profile,
            uid: String,
            isStarred: Boolean,
        ) {
            val last = kept.read(profile, KEPT_DASHBOARD_LIST, DASHBOARD_LIST)?.value.orEmpty()
            note(profile, isStarred || last.any { it.isStarred && it.uid != uid })
        }

        private suspend fun note(
            profile: Profile,
            hasStars: Boolean,
        ) {
            store.updateState(profile.id) { it.copy(hasStars = hasStars) }
        }
    }
