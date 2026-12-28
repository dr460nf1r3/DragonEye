package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.isStackWide
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardEvents
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.toZoneId
import org.dr460nf1r3.dragoneye.core.dashboard.model.zoneOf
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.dashboards.event.eventSettings
import org.dr460nf1r3.dragoneye.feature.dashboards.open.DashboardChoices
import org.dr460nf1r3.dragoneye.feature.dashboards.open.LoadedDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResults
import org.dr460nf1r3.dragoneye.feature.dashboards.open.intervalFor
import java.time.ZoneId

/**
 * The [device] is the zone of the phone. The [recent] period stands in for the one of the results until a panel has
 * one.
 */
internal fun LoadedDashboard.Ready.toContent(
    choices: DashboardChoices,
    panels: PanelResults,
    events: DashboardEvents,
    device: ZoneId,
    recent: TimeRange,
): DashboardState.Content {
    val source = resolved.dashboard
    val current = panels.takeIf { it.subject == subject } ?: PanelResults()
    val results = current.shown
    val problem = problem ?: results.values.firstNotNullOfOrNull(PanelResult::stackWideError)
    val readAt = snapshot?.takenAt ?: results.values.mapNotNull { it.answer?.readAt }.maxOrNull()
    return DashboardState.Content(
        title = source.title,
        isStarred = source.isStarred,
        window = window,
        period = snapshot?.range ?: results.values.firstNotNullOfOrNull { it.answer?.range } ?: recent,
        refresh = choices.refresh.intervalFor(source),
        zone = source.timeZone.toZoneId(device),
        panelZones =
            resolved.rows
                .flatMap { it.panels }
                .filter { it.timeZone != null }
                .associate { it.key to source.zoneOf(it).toZoneId(device) },
        variables = resolved.variables.filterNot { it.variable.isHidden || it.variable is Variable.Constant },
        links = resolved.links,
        rows = resolved.rows.mapIndexed { index, row -> row.toPanelRow(index, choices) },
        results = results,
        events = events.byPanel,
        eventSettings = eventSettings(choices, events),
        snapshot = snapshot,
        time = readAt?.let { DataTime(it, isOutdated = problem != null || current.hasNoNewAnswer) },
        problem = problem,
        isRefreshing = isLoading || panels.awaited.isNotEmpty(),
    )
}

private fun PanelResult.stackWideError() = error?.takeIf { it.isStackWide }

private fun Row.toPanelRow(
    index: Int,
    choices: DashboardChoices,
): PanelRow {
    val key = "$index ${title.orEmpty()}"
    return PanelRow(
        key = key,
        title = title,
        isCollapsed = title != null && isCollapsed xor (key in choices.toggledRows),
        panels = panels,
    )
}
