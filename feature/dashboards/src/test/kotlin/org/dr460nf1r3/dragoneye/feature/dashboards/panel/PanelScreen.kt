package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.runtime.Composable
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.feature.dashboards.UID

/** The whole screen of the [panel], for tests that do not leave it. */
internal fun panelScreen(
    panel: PanelKey,
    viewModel: FullScreenPanelViewModel,
): @Composable () -> Unit =
    {
        FullScreenPanelRoute(
            uid = UID,
            panel = panel.value,
            onBack = {},
            onSignIn = {},
            onOpenQuery = {},
            onOpenLogs = {},
            onOpenDashboard = {},
            onOpenPanel = {},
            onUseList = {},
            viewModel = viewModel,
        )
    }
