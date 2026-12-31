package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.logs.surrounding.LinePlace
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.feature.dashboards.event.AnnotationAction
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.ListingAction

internal sealed interface FullScreenPanelAction {
    data object Back : FullScreenPanelAction

    data object SignIn : FullScreenPanelAction

    /** The user stays on the panel. */
    sealed interface Own : FullScreenPanelAction

    data object Refresh : Own

    data class Zoom(
        val range: TimeRange,
    ) : Own

    data object ResetZoom : Own

    data object ApplyRange : FullScreenPanelAction

    /** Opens the [query] in the console. */
    data class OpenQuery(
        val query: PanelExpression,
    ) : FullScreenPanelAction

    /** Shows the links of the [point]. */
    data class ShowPoint(
        val point: DataPoint,
    ) : Own

    data class OpenLink(
        val link: ResolvedLink,
        val panel: PanelKey? = null,
    ) : FullScreenPanelAction

    /** Closes the links of a value and the choice of a link to several dashboards. */
    data object CloseLinks : Own

    data class OpenBrowser(
        val address: String,
    ) : FullScreenPanelAction

    data class PermitFeed(
        val host: String,
    ) : Own

    data class UseList(
        val action: ListingAction.Leave,
    ) : FullScreenPanelAction

    data class ShowLogs(
        val logs: PanelLogs,
    ) : FullScreenPanelAction

    /** Opens the lines around a line of the panel. */
    data class ShowSurrounding(
        val place: LinePlace,
    ) : FullScreenPanelAction

    data class Annotate(
        val action: AnnotationAction,
    ) : Own

    /** The queries need the number of samples that fit next to each other, and the events the [width] in dp. */
    data class Measure(
        val samples: Int,
        val width: Int,
    ) : Own
}
