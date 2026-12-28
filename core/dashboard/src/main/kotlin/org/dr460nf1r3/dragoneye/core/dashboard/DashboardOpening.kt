package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import javax.inject.Inject

/** Loads a dashboard, or its snapshot during an outage. */
internal class DashboardOpening
    @Inject
    constructor(
        private val catalog: DashboardCatalog,
        private val snapshots: SnapshotStore,
    ) {
        suspend fun open(
            profile: Profile,
            uid: String,
        ): Outcome<OpenDashboard> =
            when (val loaded = catalog.load(profile, uid)) {
                is Outcome.Success -> {
                    Outcome.Success(OpenDashboard.Live(loaded.value))
                }

                is Outcome.Failure -> {
                    val snapshot = if (loaded.error.isOutage) snapshots.read(profile.id, uid) else null
                    snapshot?.let { Outcome.Success(OpenDashboard.Snapshot(it)) } ?: loaded
                }
            }
    }
