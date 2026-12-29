package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardObserver
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.ownerOf
import javax.inject.Inject
import javax.inject.Singleton

/** The last list of dashboards of each profile. It is only in memory, because Android keeps the shortcuts. */
@Singleton
public class KnownDashboards
    @Inject
    constructor(
        private val owners: ProfileOwners,
    ) : DashboardObserver,
        ProfileData {
        private val turn = Mutex()
        private val mutableLists = MutableStateFlow(emptyMap<ProfileId, List<DashboardSummary>>())
        internal val lists: StateFlow<Map<ProfileId, List<DashboardSummary>>> = mutableLists.asStateFlow()

        override suspend fun onDashboards(
            profile: Profile,
            dashboards: List<DashboardSummary>,
        ) {
            changeFor(profile) { it + (profile.id to dashboards) }
        }

        /** An empty list removes the shortcuts. Without a list, the ones of the last process would stay. */
        override suspend fun forget(
            profile: ProfileId,
            end: ProfileEnd,
        ): Outcome<Unit> {
            turn.withLock { mutableLists.update { it + (profile to emptyList()) } }
            return Outcome.Success(Unit)
        }

        override suspend fun onStar(
            profile: Profile,
            uid: String,
            isStarred: Boolean,
        ) {
            changeFor(profile) { all ->
                val changed = all[profile.id]?.map { if (it.uid == uid) it.copy(isStarred = isStarred) else it }
                if (changed == null) all else all + (profile.id to changed)
            }
        }

        // The turn is over both steps, so an answer cannot come back after the end of the profile.
        private suspend fun changeFor(
            profile: Profile,
            change: (Map<ProfileId, List<DashboardSummary>>) -> Map<ProfileId, List<DashboardSummary>>,
        ) {
            turn.withLock { if (owners.ownerOf(profile) != null) mutableLists.update(change) }
        }
    }
