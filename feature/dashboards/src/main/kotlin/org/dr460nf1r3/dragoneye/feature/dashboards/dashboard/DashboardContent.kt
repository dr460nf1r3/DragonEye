package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.isStackWide
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardEvents
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardNotice
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.isVisibleWith
import org.dr460nf1r3.dragoneye.core.dashboard.model.toZoneId
import org.dr460nf1r3.dragoneye.core.dashboard.model.zoneOf
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.core.variableview.forUser
import org.dr460nf1r3.dragoneye.feature.dashboards.event.eventSettings
import org.dr460nf1r3.dragoneye.feature.dashboards.open.DashboardChoices
import org.dr460nf1r3.dragoneye.feature.dashboards.open.LoadedDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResults
import org.dr460nf1r3.dragoneye.feature.dashboards.open.eventsByChart
import org.dr460nf1r3.dragoneye.feature.dashboards.open.intervalFor
import org.dr460nf1r3.dragoneye.feature.dashboards.open.isBefore
import java.time.ZoneId

/**
 * The [panels] are the results of this dashboard. The [device] is the zone of the phone. The [recent] period stands in
 * for the one of the results until a panel has one.
 */
internal fun LoadedDashboard.Ready.toContent(
    choices: DashboardChoices,
    panels: PanelResults,
    events: DashboardEvents,
    device: ZoneId,
    recent: TimeRange,
): DashboardState.Content {
    val source = resolved.dashboard
    val results = panels.shown
    val problem = problem ?: results.values.firstNotNullOfOrNull(PanelResult::stackWideError)
    val readAt = snapshot?.takenAt ?: results.values.mapNotNull { it.answer?.readAt }.maxOrNull()
    val hidden =
        resolved.rows
            .flatMap { it.panels }
            .filter { it.isHiddenWith(results[it.key]) }
            .mapTo(mutableSetOf()) { it.key }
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
        variables = resolved.variables.forUser(),
        hasOwnValues = choices.selection != VariableSelection(),
        links = resolved.links,
        rows = RowTree(resolved, choices, hidden).visibleRows(),
        hiddenPanels = hidden,
        notices = source.notices + listOfNotNull(DashboardNotice.TOO_MANY_COPIES.takeIf { resolved.hasTooManyCopies }),
        results = results,
        events = eventsByChart(choices, events),
        eventSettings = eventSettings(choices, events),
        snapshot = snapshot,
        time = readAt?.let { DataTime(it, isOutdated = problem != null || panels.hasNoNewAnswer) },
        problem = problem,
        isRefreshing = isLoading || panels.awaited.isNotEmpty() || panels.isBefore(opening),
    )
}

private fun PanelResult.stackWideError() = error?.takeIf { it.isStackWide }

private fun Panel.isHiddenWith(result: PanelResult?): Boolean =
    !isVisibleWith(result?.answer ?: result?.error?.let(PanelState::Failed))
