package org.dr460nf1r3.dragoneye.feature.dashboards.navigation

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.logs.surrounding.LinePlace
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks

/** The ways from the dashboards to the screens of other modules. */
data class DashboardLinks(
    val common: CommonLinks = CommonLinks(),
    /** Opens the query of a panel in the console. */
    val onOpenQuery: (PanelExpression) -> Unit = {},
    /** Opens the logs of a panel. */
    val onOpenLogs: (PanelLogs) -> Unit = {},
    /** Opens the lines around a line of a panel. */
    val onShowSurrounding: (LinePlace) -> Unit = {},
    /** Opens the alerts that have all of the labels. */
    val onOpenAlerts: (Map<String, String>) -> Unit = {},
    /** Opens the rules with this name. */
    val onOpenRule: (String) -> Unit = {},
)
