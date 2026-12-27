package org.dr460nf1r3.dragoneye.core.surface

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** What decides about the shortcuts. A profile without an entry in [dashboards] has a list that nobody has read. */
internal data class ShortcutFacts(
    val profiles: Set<ProfileId>,
    val active: ProfileId?,
    val isAppLocked: Boolean,
    val dashboards: Map<ProfileId, List<DashboardSummary>>,
)
