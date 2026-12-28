package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.feature.dashboards.event.AnnotationAction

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

    data class ShowLogs(
        val logs: PanelLogs,
    ) : FullScreenPanelAction

    data class Annotate(
        val action: AnnotationAction,
    ) : FullScreenPanelAction

    /** The queries need the width of the chart in [pixels], and the events the [width] in dp. */
    data class Measure(
        val pixels: Int,
        val width: Int,
    ) : FullScreenPanelAction
}
