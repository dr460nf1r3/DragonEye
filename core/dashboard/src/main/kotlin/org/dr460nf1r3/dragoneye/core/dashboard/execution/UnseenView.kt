package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.model.Profile

/** For a widget or the background, where nobody chose another time and nothing refreshes by itself. */
internal fun ResolvedDashboard.unseenView(
    profile: Profile,
    widths: Map<PanelKey, Int> = emptyMap(),
): DashboardView =
    DashboardView(profile = profile, resolved = this, window = dashboard.window, refresh = null, widths = widths)
