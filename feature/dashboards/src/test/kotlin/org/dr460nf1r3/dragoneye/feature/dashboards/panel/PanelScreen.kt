package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.runtime.Composable
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.logs.surrounding.LinePlace
import org.dr460nf1r3.dragoneye.feature.dashboards.UID

/** The whole screen of the [panel], for tests that do not leave it with another link. */
internal fun panelScreen(
    panel: PanelKey,
    viewModel: FullScreenPanelViewModel,
    onShowSurrounding: (LinePlace) -> Unit = {},
): @Composable () -> Unit =
    {
        FullScreenPanelRoute(
            uid = UID,
            panel = panel.value,
            onBack = {},
            onSignIn = {},
            onOpenQuery = {},
            onOpenLogs = {},
            onShowSurrounding = onShowSurrounding,
            onOpenDashboard = {},
            onOpenPanel = {},
            onUseList = {},
            viewModel = viewModel,
        )
    }
