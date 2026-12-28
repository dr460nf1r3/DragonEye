package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.flow.last
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess

/** Opens the dashboard [uid] with its own time range. */
internal suspend fun WiredApp.resolved(
    profile: Profile,
    uid: String,
    selection: VariableSelection = VariableSelection(),
): ResolvedDashboard {
    val live = viewer.open(profile, uid).expectSuccess() as OpenDashboard.Live
    val window = live.dashboard.window
    return viewer
        .resolve(profile = profile, dashboard = live.dashboard, selection = selection, window = window)
        .expectSuccess()
}

/** The last state of each panel by its title. */
internal suspend fun WiredApp.statesByTitle(
    profile: Profile,
    resolved: ResolvedDashboard,
): Map<String, PanelState> {
    val panels = resolved.rows.flatMap { it.panels }
    val view =
        DashboardView(
            profile = profile,
            resolved = resolved,
            window = resolved.dashboard.window,
            refresh = null,
            widths = panels.associate { it.key to 1_000 },
        )
    val states = viewer.panels(view).last()
    return panels.associate { it.title to states.getValue(it.key) }
}
