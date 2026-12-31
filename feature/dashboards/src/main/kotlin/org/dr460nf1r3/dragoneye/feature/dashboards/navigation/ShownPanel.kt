package org.dr460nf1r3.dragoneye.feature.dashboards.navigation

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.ui.navigation.ScreenContent

/** A panel in full screen. */
@Immutable
data class ShownPanel(
    /** Its window is the zoomed one of the panel. */
    val dashboard: ShownDashboard,
    val key: PanelKey,
    val title: String,
) : ScreenContent
