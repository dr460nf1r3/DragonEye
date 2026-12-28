package org.dr460nf1r3.dragoneye.login

import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotStore
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import org.dr460nf1r3.dragoneye.core.surface.KnownDashboards
import org.dr460nf1r3.dragoneye.core.surface.SurfaceReadings
import javax.inject.Inject

/** What the phone keeps for the user of a profile and shows without a request. */
internal class KeptData
    @Inject
    constructor(
        private val snapshots: SnapshotStore,
        private val readings: SurfaceReadings,
        private val dashboards: KnownDashboards,
        private val queries: QueryLogStore,
    ) {
        /** For a sign-out. */
        suspend fun forget(profile: ProfileId) {
            snapshots.deleteAll(profile)
            readings.onSignOut(profile)
            dashboards.onSignOut(profile)
            onSessionEnd(profile)
        }

        /**
         * What does not stay without a session, however it ended. The same user usually signs in again, so the
         * encrypted snapshots stay, and [SurfaceReadings] forgets its values by itself.
         */
        suspend fun onSessionEnd(profile: ProfileId) {
            queries.forgetHistory(profile)
        }
    }
