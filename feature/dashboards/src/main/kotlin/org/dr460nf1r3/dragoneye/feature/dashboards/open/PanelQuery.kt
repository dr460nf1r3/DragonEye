package org.dr460nf1r3.dragoneye.feature.dashboards.open

import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import kotlin.time.Duration

/** Two equal queries need one run. The [opening] and the [refreshes] ask for new results of the same view. */
internal data class PanelQuery(
    val subject: Any,
    val view: DashboardView,
    val snapshot: DashboardSnapshot?,
    val opening: Int,
    val refreshes: Int,
)

internal fun LoadedDashboard.Ready.toQuery(
    widths: Map<PanelKey, Int>,
    refresh: RefreshChoice?,
    refreshes: Int,
): PanelQuery =
    PanelQuery(
        subject = subject,
        view = toView(widths, refresh.intervalFor(resolved.dashboard)),
        snapshot = snapshot,
        opening = opening,
        refreshes = refreshes,
    )

internal fun LoadedDashboard.Ready.toView(
    widths: Map<PanelKey, Int>,
    refresh: Duration?,
): DashboardView =
    DashboardView(profile = profile, resolved = resolved, window = window, refresh = refresh, widths = widths)

internal fun RefreshChoice?.intervalFor(dashboard: Dashboard): Duration? =
    if (this == null) dashboard.refresh else interval

internal fun LoadedDashboard.Ready.starred(isStarred: Boolean?): LoadedDashboard.Ready {
    val dashboard = resolved.dashboard
    return copy(resolved = resolved.copy(dashboard = dashboard.copy(isStarred = isStarred ?: dashboard.isStarred)))
}
