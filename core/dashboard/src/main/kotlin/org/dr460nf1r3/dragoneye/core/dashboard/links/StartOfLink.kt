package org.dr460nf1r3.dragoneye.core.dashboard.links

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.CurrentValues
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection

/** What a link gives to the dashboard that it opens. Null for the parts that the link does not have. */
internal fun startWith(
    window: TimeWindow?,
    variables: CurrentValues?,
): DashboardStart {
    val values = variables?.inLinks().orEmpty()
    return DashboardStart(window = window, selection = VariableSelection(values, fromLink = values.keys))
}
