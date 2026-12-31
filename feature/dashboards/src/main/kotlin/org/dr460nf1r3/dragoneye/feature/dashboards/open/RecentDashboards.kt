package org.dr460nf1r3.dragoneye.feature.dashboards.open

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.dashboard.RecentDashboardStore
import org.dr460nf1r3.dragoneye.core.dashboard.model.RecentDashboard
import org.dr460nf1r3.dragoneye.core.model.Profile
import java.time.Clock
import javax.inject.Inject

/** Notes each dashboard that the user sees. */
internal class RecentDashboards
    @Inject
    constructor(
        private val store: RecentDashboardStore,
        private val clock: Clock,
    ) {
        fun ofProfile(profile: Profile): Flow<List<RecentDashboard>> = store.recent(profile)

        suspend fun clear(profile: Profile) = store.clear(profile)

        /**
         * Notes the dashboard as soon as one of the [states] has something to show, so never one that is refused. The
         * states do not wait for the storage.
         */
        fun noting(
            profile: Profile,
            uid: String,
            states: Flow<LoadedDashboard>,
        ): Flow<LoadedDashboard> =
            flow {
                coroutineScope {
                    var isNoted = false
                    states.collect { state ->
                        emit(state)
                        if (!isNoted && state is LoadedDashboard.Ready) {
                            isNoted = true
                            launch { store.add(profile, RecentDashboard(uid, clock.instant())) }
                        }
                    }
                }
            }
    }
