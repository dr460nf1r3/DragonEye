package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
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

    data class OpenBrowser(
        val address: String,
    ) : FullScreenPanelAction

    data class UseList(
        val action: ListingAction,
    ) : FullScreenPanelAction

    /** The queries need the number of samples that fit next to each other. */
    data class Measure(
        val samples: Int,
    ) : FullScreenPanelAction
}
