package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.ListingAction

internal sealed interface FullScreenPanelAction {
    data object Back : FullScreenPanelAction

    data object SignIn : FullScreenPanelAction

    data object Refresh : FullScreenPanelAction

    data class Zoom(
        val range: TimeRange,
    ) : FullScreenPanelAction

    data object ResetZoom : FullScreenPanelAction

    data object ApplyRange : FullScreenPanelAction

    /** Opens the [query] in the console. */
    data class OpenQuery(
        val query: PanelExpression,
    ) : FullScreenPanelAction

    /** Shows the links of the [point]. */
    data class ShowPoint(
        val point: DataPoint,
    ) : FullScreenPanelAction

    data class OpenLink(
        val link: ResolvedLink,
    ) : FullScreenPanelAction

    /** Closes the links of a value and the choice of a link to several dashboards. */
    data object CloseLinks : FullScreenPanelAction

    data class OpenBrowser(
        val address: String,
    ) : FullScreenPanelAction

    data class PermitFeed(
        val host: String,
    ) : FullScreenPanelAction

    data class UseList(
        val action: ListingAction.Leave,
    ) : FullScreenPanelAction

    /** The queries need the number of samples that fit next to each other. */
    data class Measure(
        val samples: Int,
    ) : FullScreenPanelAction
}
