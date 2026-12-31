package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.variableview.VariableEvent
import org.dr460nf1r3.dragoneye.feature.dashboards.event.EventAction
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.ListingAction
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

    /** What the user chose for the whole dashboard. */
    sealed interface View : DashboardAction

    data class ShowWindow(
        val window: TimeWindow,
    ) : View

    /** Null turns the refresh off. */
    data class RefreshEvery(
        val interval: Duration?,
    ) : View

    data class ChangeVariables(
        val event: VariableEvent,
    ) : View

    /** The [parent] is the key of the row or the tab around the [tab]. */
    data class ShowTab(
        val parent: String,
        val tab: String,
    ) : View

    /** The [panel] of this dashboard opens after the [link]. */
    data class OpenLink(
        val link: ResolvedLink,
        val panel: PanelKey? = null,
    ) : DashboardAction

    /** For the annotations and the alert states. */
    data class ChangeEvents(
        val action: EventAction,
    ) : DashboardAction

    /** Closes the choice of a link to several dashboards. */
    data object CloseLink : DashboardAction

    data class OpenPanel(
        val key: PanelKey,
    ) : DashboardAction

    data class PermitFeed(
        val host: String,
    ) : DashboardAction

    data class UseList(
        val action: ListingAction.Leave,
    ) : DashboardAction

    /** The [width] is the number of samples that fit next to each other. Null when the panel leaves the screen. */
    data class ShowPanel(
        val key: PanelKey,
        val width: Int?,
    ) : DashboardAction
}

internal fun ListingAction.toDashboardAction(): DashboardAction =
    when (this) {
        is ListingAction.OpenLink -> DashboardAction.OpenLink(link, panel)
        is ListingAction.PermitFeed -> DashboardAction.PermitFeed(host)
        is ListingAction.Leave -> DashboardAction.UseList(this)
    }
