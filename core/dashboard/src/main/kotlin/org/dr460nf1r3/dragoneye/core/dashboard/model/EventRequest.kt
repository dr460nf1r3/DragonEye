package org.dr460nf1r3.dragoneye.core.dashboard.model

import org.dr460nf1r3.dragoneye.core.model.Profile
import kotlin.time.Duration

/** The annotations and alert states that a screen shows. Unlike [DashboardView], it does not change with a scroll. */
public data class EventRequest(
    val profile: Profile,
    val resolved: ResolvedDashboard,
    val window: TimeWindow,
    val refresh: Duration?,
    /** The queries of the dashboard, with the switches of the user. */
    val queries: List<AnnotationQuery>,
    val hasAlertStates: Boolean,
    /** The width of the widest chart in dp. */
    val width: Int,
    /** Null means all charts of the dashboard. */
    val panel: PanelKey? = null,
)
