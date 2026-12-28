package org.dr460nf1r3.dragoneye.core.dashboard.links

import org.dr460nf1r3.dragoneye.core.dashboard.execution.panel
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.CurrentValues
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.MOST_SIGNS
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.PageAddress
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.variablesOf

/**
 * The address of the [panel] in the web interface, for a panel that the app cannot draw. The copies of a repeated panel
 * all have the address of the original one.
 */
public fun ResolvedDashboard.addressOf(
    panel: PanelKey,
    grafanaUrl: String,
    window: TimeWindow,
): String {
    val id = panel.value.substringBefore('/')
    val page = PageAddress("${grafanaUrl.trimEnd('/')}$DASHBOARD_PATH${dashboard.uid}", window, dashboard.timeZone)
    val around = panel(panel)?.let(::variablesOf) ?: variables
    val values = CurrentValues(around, VariableSelection()).addressQuery(room = MOST_SIGNS)
    val queries = listOf("viewPanel=panel-$id", page.timeQuery, values).filter(String::isNotEmpty)
    return queries.joinToString("&", prefix = "${page.path}?")
}
