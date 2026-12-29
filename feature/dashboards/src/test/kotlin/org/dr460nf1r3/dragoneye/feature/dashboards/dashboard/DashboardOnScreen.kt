package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.variableview.VariableLookup
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.ListingAction
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.resolved
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.dr460nf1r3.dragoneye.testing.screens.settle
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard as sampleDashboard

@Composable
internal fun DashboardOnScreen(
    viewModelOf: () -> DashboardViewModel,
    onOpenPanel: (PanelKey) -> Unit = {},
    onOpenDashboard: (ResolvedLink.Target.OneDashboard) -> Unit = {},
    onSignIn: () -> Unit = {},
    onUseList: (ListingAction.Leave) -> Unit = {},
) {
    DragonEyeTheme(isMotionRemoved = true) {
        AtTime(NOW) {
            DashboardRoute(
                key = DashboardKey(UID),
                onBack = {},
                onOpenPanel = onOpenPanel,
                onOpenDashboard = onOpenDashboard,
                onSignIn = onSignIn,
                onUseList = onUseList,
                viewModel = viewModelOf(),
            )
        }
    }
}

/** Opens a dashboard with one panel and these [variables]. */
internal fun ComposeContentTestRule.open(
    screens: ScreenEnvironment,
    vararg variables: ResolvedVariable,
) {
    screens.viewer.resolution = { dashboard, _ -> Outcome.Success(resolved(dashboard, *variables)) }
    screens.serve(sampleDashboard(row(panel("cpu"))))
    openServed(screens)
}

/** Opens what the test put into the [screens]. */
internal fun ComposeContentTestRule.openServed(screens: ScreenEnvironment) {
    val viewModel = screens.dashboard()
    setContent { DashboardOnScreen(viewModelOf = { viewModel }) }
    settle()
}

internal fun dashboardPicture(
    name: String,
    state: DashboardState,
) = picture(name) { DashboardAtNow(state) }

/** The time of the phone is the one of the samples. */
@Composable
internal fun DashboardAtNow(
    state: DashboardState,
    snackbars: SnackbarHostState = remember { SnackbarHostState() },
) {
    AtTime(NOW) {
        DashboardScreen(
            state = state,
            lookup = VariableLookup.None,
            onBack = {},
            onAction = {},
            snackbars = snackbars,
        )
    }
}
