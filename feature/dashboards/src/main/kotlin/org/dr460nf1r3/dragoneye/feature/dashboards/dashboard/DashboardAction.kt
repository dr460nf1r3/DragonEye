package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.variableview.VariableEvent
import kotlin.time.Duration

internal sealed interface DashboardAction {
    data object Refresh : DashboardAction

    data object SignIn : DashboardAction

    data class Star(
        val isStarred: Boolean,
    ) : DashboardAction

    data class ToggleRow(
        val key: String,
    ) : DashboardAction

    data class ShowWindow(
        val window: TimeWindow,
    ) : DashboardAction

    /** Null turns the refresh off. */
    data class RefreshEvery(
        val interval: Duration?,
    ) : DashboardAction

    data class ChangeVariables(
        val event: VariableEvent,
    ) : DashboardAction

    /** The [parent] is the key of the row or the tab around the [tab]. */
    data class ShowTab(
        val parent: String,
        val tab: String,
    ) : DashboardAction

    data class OpenLink(
        val link: ResolvedLink,
    ) : DashboardAction

    /** Closes the choice of a link to several dashboards. */
    data object CloseLink : DashboardAction

    data class OpenPanel(
        val key: PanelKey,
    ) : DashboardAction

    /** The [width] in pixels is null when the panel leaves the screen. */
    data class ShowPanel(
        val key: PanelKey,
        val width: Int?,
    ) : DashboardAction
}
