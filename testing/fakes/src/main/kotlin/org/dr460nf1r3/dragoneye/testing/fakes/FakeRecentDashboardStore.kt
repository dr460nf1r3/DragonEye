package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.dashboard.RecentDashboardStore
import org.dr460nf1r3.dragoneye.core.dashboard.model.RecentDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.withNewest
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.ownerOf

/** As on the phone, each user of a profile only has the own dashboards. */
class FakeRecentDashboardStore(
    private val owners: ProfileOwners = FakeProfileOwners(),
) : RecentDashboardStore {
    private val opened = MutableStateFlow(emptyMap<Pair<ProfileId, String>, List<RecentDashboard>>())

    override fun recent(profile: Profile): Flow<List<RecentDashboard>> =
        combine(opened, owners.owner(profile)) { all, owner -> owner?.let { all[profile.id to it] }.orEmpty() }

    override suspend fun add(
        profile: Profile,
        dashboard: RecentDashboard,
    ) {
        val key = profile.id to (owners.ownerOf(profile) ?: return)
        opened.update { it + (key to it[key].orEmpty().withNewest(dashboard)) }
    }

    override suspend fun clear(profile: Profile) {
        opened.update { all -> all.filterKeys { it != profile.id to owners.ownerOf(profile) } }
    }
}
