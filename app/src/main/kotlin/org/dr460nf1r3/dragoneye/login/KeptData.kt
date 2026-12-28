package org.dr460nf1r3.dragoneye.login

import org.dr460nf1r3.dragoneye.core.dashboard.ChoiceStore
import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotStore
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.surface.KnownDashboards
import org.dr460nf1r3.dragoneye.core.surface.SurfaceReadings
import javax.inject.Inject

/** What the phone keeps of the servers and shows without a request. */
internal class KeptData
    @Inject
    constructor(
        private val snapshots: SnapshotStore,
        private val choices: ChoiceStore,
        private val readings: SurfaceReadings,
        private val dashboards: KnownDashboards,
    ) {
        suspend fun forget(profile: ProfileId) {
            snapshots.deleteAll(profile)
            choices.deleteAll(profile)
            readings.onSignOut(profile)
            dashboards.onSignOut(profile)
        }
    }
