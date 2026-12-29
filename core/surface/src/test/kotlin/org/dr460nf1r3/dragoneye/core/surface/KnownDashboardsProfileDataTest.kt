package org.dr460nf1r3.dragoneye.core.surface

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.testing.fakes.contract.ProfileDataContract

class KnownDashboardsProfileDataTest : ProfileDataContract() {
    override val data = KnownDashboards(owners)

    override suspend fun write(profile: Profile) {
        val dashboard =
            DashboardSummary(uid = "node", title = "Node", folder = null, tags = emptyList(), isStarred = false)
        data.onDashboards(profile, listOf(dashboard))
        data.onStar(profile, "node", isStarred = true)
    }

    override suspend fun hasData(profile: Profile): Boolean =
        data.lists.value[profile.id]
            .orEmpty()
            .isNotEmpty()
}
