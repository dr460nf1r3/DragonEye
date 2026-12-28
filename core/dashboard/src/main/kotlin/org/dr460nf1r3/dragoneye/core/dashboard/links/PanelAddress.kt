package org.dr460nf1r3.dragoneye.core.dashboard.links

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow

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
    val queries = listOf("viewPanel=panel-$id", timeQueryOf(window), variableQueryOf(variables))
    val query = queries.filter(String::isNotEmpty).joinToString("&")
    return "${grafanaUrl.trimEnd('/')}$DASHBOARD_PATH${dashboard.uid}?$query"
}
