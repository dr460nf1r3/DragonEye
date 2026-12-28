package org.dr460nf1r3.dragoneye.feature.dashboards.list

import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotStore
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.feature.dashboards.open.SnapshotAge
import java.time.Clock
import javax.inject.Inject

/** The dashboards that the phone can show without the stack. */
internal class KeptDashboards
    @Inject
    constructor(
        private val snapshots: SnapshotStore,
        private val clock: Clock,
    ) {
        suspend fun list(profile: ProfileId): List<KeptDashboard> =
            snapshots
                .list(profile)
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
                .map { snapshot ->
                    KeptDashboard(
                        uid = snapshot.uid,
                        title = snapshot.title,
                        age = SnapshotAge(takenAt = snapshot.takenAt, now = clock.instant()),
                    )
                }

        /** Another client can take a star back or delete a dashboard, so the list of the server decides what stays. */
        suspend fun retainStarred(
            profile: ProfileId,
            dashboards: List<DashboardSummary>,
        ) {
            val starred = dashboards.filter { it.isStarred }.mapTo(mutableSetOf()) { it.uid }
            snapshots.list(profile).filterNot { it.uid in starred }.forEach { snapshots.delete(profile, it.uid) }
        }
    }
