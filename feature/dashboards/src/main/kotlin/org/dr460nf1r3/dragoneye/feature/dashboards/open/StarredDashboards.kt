package org.dr460nf1r3.dragoneye.feature.dashboards.open

import dagger.hilt.android.scopes.ActivityRetainedScoped
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.ownerOf
import javax.inject.Inject

/** The stars that the user changed since the server gave them, so the list and the dashboard show the same. */
@ActivityRetainedScoped
internal class StarredDashboards
    @Inject
    constructor(
        private val catalog: DashboardCatalog,
        private val owners: ProfileOwners,
    ) {
        // By the owner of the profile and the UID of the dashboard.
        private val changed = MutableStateFlow(emptyMap<Pair<String?, String>, Boolean>())

        /** By the UID of the dashboard. */
        fun changes(profile: Profile): Flow<Map<String, Boolean>> =
            combine(changed, owners.owner(profile)) { all, owner ->
                all.filterKeys { it.first == owner }.mapKeys { it.key.second }
            }

        /** Shows the star at once, and takes it back if the server refuses it. */
        suspend fun set(
            profile: Profile,
            uid: String,
            isStarred: Boolean,
        ): StackError? {
            val key = owners.ownerOf(profile) to uid
            val previous = changed.value.filterKeys { it == key }
            changed.update { it + (key to isStarred) }
            val failure = catalog.setStarred(profile, uid, isStarred) as? Outcome.Failure
            if (failure != null) changed.update { it - key + previous }
            return failure?.error
        }

        /** The server just gave the stars of the [profile]. */
        suspend fun forget(profile: Profile) {
            val owner = owners.ownerOf(profile)
            changed.update { all -> all.filterKeys { it.first != owner } }
        }
    }
