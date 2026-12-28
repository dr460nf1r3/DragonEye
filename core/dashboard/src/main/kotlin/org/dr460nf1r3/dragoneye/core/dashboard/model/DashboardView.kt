package org.dr460nf1r3.dragoneye.core.dashboard.model

import org.dr460nf1r3.dragoneye.core.model.Profile
import kotlin.time.Duration

/** What the screen shows. [widths] has the width in pixels of each visible panel, and only these are queried. */
public data class DashboardView(
    val profile: Profile,
    val resolved: ResolvedDashboard,
    val window: TimeWindow = resolved.dashboard.window,
    val refresh: Duration? = null,
    val widths: Map<PanelKey, Int>,
)
