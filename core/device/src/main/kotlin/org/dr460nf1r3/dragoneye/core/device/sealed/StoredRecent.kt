package org.dr460nf1r3.dragoneye.core.device.sealed

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.RecentDashboard
import org.dr460nf1r3.dragoneye.core.model.ProfileId

@Serializable
internal data class StoredRecent(
    val profiles: Map<ProfileId, OfOwner> = emptyMap(),
) {
    /** The [owner] is a digest. */
    @Serializable
    data class OfOwner(
        val owner: String,
        val dashboards: List<RecentDashboard>,
    )
}

/** Empty without an [owner]. */
internal fun StoredRecent.dashboardsOf(
    profile: ProfileId,
    owner: String?,
): List<RecentDashboard> = profiles[profile]?.takeIf { it.owner == owner }?.dashboards.orEmpty()
