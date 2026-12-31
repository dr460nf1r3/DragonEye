package org.dr460nf1r3.dragoneye.feature.dashboards.open

import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import kotlin.time.Duration

/** The variables of the [dashboard] load again if one of these parts changes. */
internal data class ResolutionRequest(
    val dashboard: Dashboard,
    val window: TimeWindow,
    val selection: VariableSelection,
    val refresh: Duration?,
)

/** True if a refresh of the panels also loads a variable. */
internal val ResolutionRequest.hasTimeVariables: Boolean
    get() =
        (dashboard.variables + dashboard.rows.flatMap { it.variables })
            .any { it is Variable.Query && it.hasTimeRefresh }

internal fun DashboardChoices.requestFor(source: Dashboard): ResolutionRequest =
    ResolutionRequest(
        dashboard = source.copy(timeZone = timeZone ?: source.timeZone),
        window = window ?: source.window,
        selection = selection,
        refresh = refresh.intervalFor(source),
    )
