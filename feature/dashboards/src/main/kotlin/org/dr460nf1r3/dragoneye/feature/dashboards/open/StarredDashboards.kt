package org.dr460nf1r3.dragoneye.feature.dashboards.open

import dagger.hilt.android.scopes.ActivityRetainedScoped
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotStore
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import javax.inject.Inject

/** The stars that the user changed since the server gave them, so the list and the dashboard show the same. */
@ActivityRetainedScoped
internal class StarredDashboards
    @Inject
    constructor(
        private val catalog: DashboardCatalog,
        private val snapshots: SnapshotStore,
    ) {
        private val changed = MutableStateFlow(emptyMap<Pair<ProfileId, String>, Boolean>())

        /** By the UID of the dashboard. */
        fun changes(profile: ProfileId): Flow<Map<String, Boolean>> =
            changed.map { all -> all.filterKeys { it.first == profile }.mapKeys { it.key.second } }

        /** Shows the star at once, and takes it back if the server refuses it. Without a star there is no snapshot. */
        suspend fun set(
            profile: Profile,
            uid: String,
            isStarred: Boolean,
        ): StackError? {
            val key = profile.id to uid
            val previous = changed.value.filterKeys { it == key }
            changed.update { it + (key to isStarred) }
            val failure = catalog.setStarred(profile, uid, isStarred) as? Outcome.Failure
            if (failure != null) {
                changed.update { it - key + previous }
            } else if (!isStarred) {
                snapshots.delete(profile.id, uid)
            }
            return failure?.error
        }

        /** The server just gave the stars of [profile]. */
        fun forget(profile: ProfileId) {
            changed.update { all -> all.filterKeys { it.first != profile } }
        }
    }
