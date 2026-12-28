package org.dr460nf1r3.dragoneye.login

import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotStore
import org.dr460nf1r3.dragoneye.core.model.KeptContent
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.notify.ShownNotifications
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import org.dr460nf1r3.dragoneye.core.surface.KnownDashboards
import org.dr460nf1r3.dragoneye.core.surface.SurfaceReadings
import javax.inject.Inject

/** What the phone and its watch keep for the user of a profile and show without a request. */
internal class KeptData
    @Inject
    constructor(
        private val snapshots: SnapshotStore,
        private val readings: SurfaceReadings,
        private val dashboards: KnownDashboards,
        private val contents: Set<@JvmSuppressWildcards KeptContent>,
        private val queries: QueryLogStore,
        private val notifications: ShownNotifications,
    ) {
        /** For a sign-out. */
        suspend fun forget(profile: ProfileId) {
            snapshots.deleteAll(profile)
            readings.onSignOut(profile)
            dashboards.onSignOut(profile)
            contents.forEach { it.forget(profile, ReadProblem.SIGNED_OUT) }
            queries.forgetHistory(profile)
            notifications.forget(profile)
        }

        /**
         * What does not stay without a session, however it ended. The same user usually signs in again, so the
         * encrypted snapshots stay. The readings of the widgets follow the answer that ended the session.
         */
        suspend fun onSessionEnd(profile: ProfileId) {
            queries.forgetHistory(profile)
            notifications.endSession(profile)
        }
    }
