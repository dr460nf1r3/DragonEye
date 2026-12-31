package org.dr460nf1r3.dragoneye.feature.dashboards.open

import org.dr460nf1r3.dragoneye.core.dashboard.events.chartsWithEvents
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardEvents
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey

/** The last events of a dashboard. With another [subject] they are for other variables or another profile. */
internal data class KeptEvents(
    val subject: Any? = null,
    val events: DashboardEvents = DashboardEvents(),
)

/** Not the time, because the events from before a zoom are still correct where the chart shows them. */
internal val LoadedDashboard.Ready.eventSubject: Any
    get() = Triple(profile.id, resolved.dashboard.uid, resolved.variables)

internal fun KeptEvents.eventsFor(ready: LoadedDashboard.Ready): DashboardEvents =
    if (subject == ready.eventSubject) events else DashboardEvents()

/**
 * What each chart shows of the [events]. A chart that can get some has an empty list until then, because it keeps the
 * space for their marks. A chart without an entry cannot have any.
 */
internal fun LoadedDashboard.Ready.eventsByChart(
    choices: DashboardChoices,
    events: DashboardEvents,
): Map<PanelKey, List<ChartEvent>> {
    val possible = resolved.chartsWithEvents(choices.switched(resolved.dashboard.annotations), choices.hasAlertStates)
    return possible.associateWith { emptyList<ChartEvent>() } + events.byPanel.filterValues { it.isNotEmpty() }
}
