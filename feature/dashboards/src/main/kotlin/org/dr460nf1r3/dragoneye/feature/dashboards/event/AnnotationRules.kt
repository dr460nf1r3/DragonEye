package org.dr460nf1r3.dragoneye.feature.dashboards.event

import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.feature.dashboards.open.DashboardChoices
import org.dr460nf1r3.dragoneye.feature.dashboards.open.LoadedDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open.switched

/** Without the query that shows it, a new annotation would not appear. Grafana has the same rule. */
internal fun LoadedDashboard.Ready.isAddingAllowed(
    panel: Panel,
    choices: DashboardChoices,
): Boolean {
    val dashboard = resolved.dashboard
    return snapshot == null &&
        panel.id != null &&
        dashboard.annotationRights.isAddingAllowed &&
        choices.switched(dashboard.annotations).any { it.isBuiltIn && it.isOn }
}

/** Only the annotations of the user, because a wrong tap must not change the note of another person. */
internal fun LoadedDashboard.Ready.toShown(
    event: ChartEvent,
    login: String?,
): ShownEvent {
    val rights = resolved.dashboard.annotationRights
    val isOwn =
        snapshot == null &&
            event is ChartEvent.Annotation &&
            event.id != null &&
            event.dashboardUid == resolved.dashboard.uid &&
            login != null &&
            event.author == login
    return ShownEvent(
        event = event,
        isEditable = isOwn && rights.isEditingAllowed,
        isDeletable = isOwn && rights.isDeletingAllowed,
    )
}
