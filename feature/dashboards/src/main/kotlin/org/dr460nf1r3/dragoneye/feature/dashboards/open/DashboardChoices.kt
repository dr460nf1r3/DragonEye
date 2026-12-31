package org.dr460nf1r3.dragoneye.feature.dashboards.open

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.auth.owner.ScreenOwner
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection

/** What the user changed in an open dashboard. Null means that the value of the dashboard counts. */
@Serializable
internal data class DashboardChoices(
    /** Null until the dashboard loads. A value can be the name of a host, so nobody else gets the choices. */
    val owner: ScreenOwner? = null,
    val window: TimeWindow? = null,
    val timeZone: DashboardZone? = null,
    val refresh: RefreshChoice? = null,
    val selection: VariableSelection = VariableSelection(),
    /** The rows that are not in the state in which the dashboard has them. */
    val toggledRows: Set<String> = emptySet(),
    /** The selected tab by the key of the row or the tab around it. */
    val tabs: Map<String, String> = emptyMap(),
    /** Only the annotation queries that are not as the dashboard has them, with their names. */
    val annotations: Map<String, Boolean> = emptyMap(),
    val hasAlertStates: Boolean = true,
)

/** The annotation queries of a dashboard, with the switches of the user. */
internal fun DashboardChoices.switched(queries: List<AnnotationQuery>): List<AnnotationQuery> =
    queries.map { it.copy(isOn = annotations[it.name] ?: it.isOn) }
