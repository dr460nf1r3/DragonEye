package org.dr460nf1r3.dragoneye.login

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.alerts.AlertObserver
import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotStore
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.surface.KnownDashboards
import org.dr460nf1r3.dragoneye.core.surface.SurfaceReadings
import javax.inject.Inject

/** What the phone and its watch keep of the servers and show without a request. */
internal class KeptData
    @Inject
    constructor(
        private val snapshots: SnapshotStore,
        private val readings: SurfaceReadings,
        private val dashboards: KnownDashboards,
        private val profiles: ProfileStore,
        private val observers: Set<@JvmSuppressWildcards AlertObserver>,
    ) {
        suspend fun forget(profile: ProfileId) {
            snapshots.deleteAll(profile)
            readings.onSignOut(profile)
            dashboards.onSignOut(profile)
            tellObservers(profile)
        }

        private suspend fun tellObservers(id: ProfileId) {
            val profile = profiles.profiles.first().find { it.id == id } ?: return
            observers.forEach { it.onAlerts(profile, Outcome.Failure(StackError.SignedOut)) }
        }
    }
