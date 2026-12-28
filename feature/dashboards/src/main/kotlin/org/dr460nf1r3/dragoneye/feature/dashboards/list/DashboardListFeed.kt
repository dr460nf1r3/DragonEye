package org.dr460nf1r3.dragoneye.feature.dashboards.list

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.kept.DASHBOARD_LIST
import org.dr460nf1r3.dragoneye.core.dashboard.kept.KEPT_DASHBOARD
import org.dr460nf1r3.dragoneye.core.dashboard.kept.KEPT_DASHBOARD_LIST
import org.dr460nf1r3.dragoneye.core.kept.KeptAttempt
import org.dr460nf1r3.dragoneye.core.kept.KeptFeed
import org.dr460nf1r3.dragoneye.core.kept.KeptStore
import org.dr460nf1r3.dragoneye.core.model.DeviceNetwork
import org.dr460nf1r3.dragoneye.core.model.Profile
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

/** The dashboards of a profile, and which of them the phone can show without the stack. */
internal class DashboardListFeed
    @Inject
    constructor(
        catalog: DashboardCatalog,
        private val store: KeptStore,
        network: DeviceNetwork,
        clock: Clock,
    ) {
        private val feed =
            KeptFeed(
                network = network,
                attempt =
                    KeptAttempt(
                        clock = clock,
                        kept = { store.read(it, KEPT_DASHBOARD_LIST, DASHBOARD_LIST) },
                        read = { catalog.search(it, text = "") },
                    ),
            )

        /** Collect it again for a refresh. */
        fun readings(profile: Profile): Flow<DashboardListReading> =
            feed.readings(profile).map { list ->
                DashboardListReading(list, saved = list.problem?.let { savedTimes(profile) })
            }

        private suspend fun savedTimes(profile: Profile): Map<String, Instant> =
            store.headers(profile, KEPT_DASHBOARD).associate { it.id to it.readAt }
    }
