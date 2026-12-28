package org.dr460nf1r3.dragoneye.core.dashboard.model

import org.dr460nf1r3.dragoneye.core.model.Profile
import kotlin.time.Duration

/**
 * What the screen shows. [widths] has each visible panel, and only these are queried. The width is in pixels, or in
 * columns for a panel with a [leastColumnWidth].
 */
public data class DashboardView(
    val profile: Profile,
    val resolved: ResolvedDashboard,
    val window: TimeWindow = resolved.dashboard.window,
    val refresh: Duration? = null,
    val widths: Map<PanelKey, Int>,
)
