package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardObserver
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import javax.inject.Inject
import javax.inject.Singleton

/** The last list of dashboards of each profile. It is only in memory, because Android keeps the shortcuts. */
@Singleton
public class KnownDashboards
    @Inject
    constructor() :
    DashboardObserver,
        ProfileData {
        private val mutableLists = MutableStateFlow(emptyMap<ProfileId, List<DashboardSummary>>())
        internal val lists: StateFlow<Map<ProfileId, List<DashboardSummary>>> = mutableLists.asStateFlow()

        override suspend fun onDashboards(
            profile: Profile,
            dashboards: List<DashboardSummary>,
        ) {
            mutableLists.update { it + (profile.id to dashboards) }
        }

        /** An empty list removes the shortcuts. Without a list, the ones of the last process would stay. */
        override suspend fun forget(
            profile: ProfileId,
            end: ProfileEnd,
        ) {
            mutableLists.update { it + (profile to emptyList()) }
        }

        override suspend fun onStar(
            profile: Profile,
            uid: String,
            isStarred: Boolean,
        ) {
            mutableLists.update { all ->
                val changed = all[profile.id]?.map { if (it.uid == uid) it.copy(isStarred = isStarred) else it }
                if (changed == null) all else all + (profile.id to changed)
            }
        }
    }
