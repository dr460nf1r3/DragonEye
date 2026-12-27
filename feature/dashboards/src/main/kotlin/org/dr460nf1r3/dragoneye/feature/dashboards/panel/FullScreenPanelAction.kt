package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import org.dr460nf1r3.dragoneye.core.model.TimeRange

internal sealed interface FullScreenPanelAction {
    data object Back : FullScreenPanelAction

    data object SignIn : FullScreenPanelAction

    data object Refresh : FullScreenPanelAction

    data class Zoom(
        val range: TimeRange,
    ) : FullScreenPanelAction

    data object ResetZoom : FullScreenPanelAction

    data object ApplyRange : FullScreenPanelAction

    /** The queries need the width of the chart in [pixels]. */
    data class Measure(
        val pixels: Int,
    ) : FullScreenPanelAction
}
