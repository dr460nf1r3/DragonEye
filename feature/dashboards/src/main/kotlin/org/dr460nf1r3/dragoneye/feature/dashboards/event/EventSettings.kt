package org.dr460nf1r3.dragoneye.feature.dashboards.event

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardEvents
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventNotice
import org.dr460nf1r3.dragoneye.feature.dashboards.open.DashboardChoices
import org.dr460nf1r3.dragoneye.feature.dashboards.open.LoadedDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open.switched

/** The switches of a dashboard, and why its charts can show less than Grafana. */
@Immutable
internal data class EventSettings(
    val queries: List<AnnotationQuery>,
    val hasAlertStates: Boolean,
    val notices: List<EventNotice>,
    /** False for a snapshot, because no server can answer a change. */
    val hasSwitches: Boolean = true,
)

/** Null for a snapshot without a notice, because it has nothing to choose. */
internal fun LoadedDashboard.Ready.eventSettings(
    choices: DashboardChoices,
    events: DashboardEvents,
): EventSettings? =
    if (snapshot == null) {
        EventSettings(
            queries = choices.switched(resolved.dashboard.annotations).filterNot { it.isHidden },
            hasAlertStates = choices.hasAlertStates,
            notices = events.notices,
        )
    } else {
        EventSettings(queries = emptyList(), hasAlertStates = false, notices = events.notices, hasSwitches = false)
            .takeIf { it.notices.isNotEmpty() }
    }
