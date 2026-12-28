package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.flow.last
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.model.Profile

/** The last state of each panel by its title. */
internal suspend fun WiredApp.statesByTitle(
    profile: Profile,
    resolved: ResolvedDashboard,
    width: Int = 1_000,
): Map<String, PanelState> {
    val panels = resolved.rows.flatMap { it.panels }
    val view =
        DashboardView(
            profile = profile,
            resolved = resolved,
            window = resolved.dashboard.window,
            refresh = null,
            widths = panels.associate { it.key to width },
        )
    val states = viewer.panels(view).last()
    return panels.associate { it.title to states.getValue(it.key) }
}
