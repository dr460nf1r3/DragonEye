package org.dr460nf1r3.dragoneye.feature.dashboards.open

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection

/** What the user changed in an open dashboard. Null means that the value of the dashboard counts. */
@Serializable
internal data class DashboardChoices(
    /** Null until the dashboard loads. */
    val owner: ChoiceOwner? = null,
    val window: TimeWindow? = null,
    val refresh: RefreshChoice? = null,
    val selection: VariableSelection = VariableSelection(),
    /** The rows that are not in the state in which the dashboard has them. */
    val toggledRows: Set<String> = emptySet(),
    /** The selected tab by the key of the row or the tab around it. */
    val tabs: Map<String, String> = emptyMap(),
)
