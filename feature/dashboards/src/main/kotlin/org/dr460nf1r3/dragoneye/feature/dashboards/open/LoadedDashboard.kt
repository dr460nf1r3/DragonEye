package org.dr460nf1r3.dragoneye.feature.dashboards.open

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError

internal sealed interface LoadedDashboard {
    data object Loading : LoadedDashboard

    data class Failed(
        val error: StackError,
    ) : LoadedDashboard

    data class Ready(
        val profile: Profile,
        val resolved: ResolvedDashboard,
        val window: TimeWindow,
        val selection: VariableSelection,
        val opening: Int,
        /** Null as soon as the stack gave the dashboard. */
        val snapshot: DashboardSnapshot? = null,
        val isLoading: Boolean = false,
        /** Why the last change or refresh did not work. The rest of the state is then from before it. */
        val problem: StackError? = null,
    ) : LoadedDashboard {
        val subject: Any = toView().subject
    }
}

/** Results with another subject can be for other variables or another time. */
internal val DashboardView.subject: Any
    get() = Triple(profile.id, resolved.copy(dashboard = resolved.dashboard.copy(isStarred = false)), window)
