package org.dr460nf1r3.dragoneye.feature.dashboards.open

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardEvents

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
