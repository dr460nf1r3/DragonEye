package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.runtime.Composable
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.logs.surrounding.LinePlace
import org.dr460nf1r3.dragoneye.core.ui.navigation.Prefill
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.AnnotationContent
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.FullScreenPanelKey

/** The whole screen of the [panel], for tests that do not leave it with another link. */
internal fun panelScreen(
    panel: PanelKey,
    viewModel: FullScreenPanelViewModel,
    onShowSurrounding: (LinePlace) -> Unit = {},
    prefill: Prefill<AnnotationContent>? = null,
): @Composable () -> Unit =
    {
        FullScreenPanelRoute(
            key = FullScreenPanelKey(uid = UID, panel = panel.value, prefill = prefill),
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
