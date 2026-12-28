package org.dr460nf1r3.dragoneye.core.dashboard.kept

import org.dr460nf1r3.dragoneye.core.dashboard.DashboardObserver
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.kept.KeptEntry
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.Profile
import java.time.Clock
import javax.inject.Inject

/** Keeps the list of dashboards. Another client can take a star back, so the list also decides which results stay. */
internal class DashboardKeeper
    @Inject
    constructor(
        private val writer: KeptWriter,
        private val clock: Clock,
    ) : DashboardObserver {
        override suspend fun onDashboards(
            profile: Profile,
            dashboards: List<DashboardSummary>,
        ) {
            val list = Dated(dashboards, clock.instant())
            writer.save(profile, KeptEntry(KEPT_DASHBOARD_LIST, DASHBOARD_LIST, list))
            writer
                .retain(profile = profile, kind = KEPT_DASHBOARD, list = KEPT_DASHBOARD_LIST, listId = DASHBOARD_LIST) {
                    it.filter(DashboardSummary::isStarred).mapTo(mutableSetOf(), DashboardSummary::uid)
                }
        }

        override suspend fun onStar(
            profile: Profile,
            uid: String,
            isStarred: Boolean,
        ) {
            writer.change(profile, KEPT_DASHBOARD_LIST, DASHBOARD_LIST) { all ->
                all.map { if (it.uid == uid) it.copy(isStarred = isStarred) else it }
            }
            if (!isStarred) writer.delete(profile, KEPT_DASHBOARD, uid)
        }

        override suspend fun onRefusal(
            profile: Profile,
            uid: String?,
        ) {
            if (uid == null) {
                writer.delete(profile, KEPT_DASHBOARD_LIST, DASHBOARD_LIST)
            } else {
                writer.delete(profile, KEPT_DASHBOARD, uid)
            }
        }
    }
