package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.diagram.PanelFiles
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.address.ServerAddress
import org.dr460nf1r3.dragoneye.core.ui.address.addressOpener
import org.dr460nf1r3.dragoneye.core.ui.layout.SmallTopBar
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.dashboards.event.DeskState
import org.dr460nf1r3.dragoneye.feature.dashboards.event.EventWindows
import org.dr460nf1r3.dragoneye.feature.dashboards.link.leave
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.ListingAction

private val LOW_WINDOW = 480.dp

@Composable
internal fun FullScreenPanelRoute(
    uid: String,
    panel: String,
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onOpenQuery: (PanelExpression) -> Unit,
    onOpenDashboard: (ResolvedLink.Target.OneDashboard) -> Unit,
    onUseList: (ListingAction.Leave) -> Unit,
    onOpenLogs: (PanelLogs) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FullScreenPanelViewModel =
        hiltViewModel<FullScreenPanelViewModel, FullScreenPanelViewModel.Factory> { it.create(uid, panel) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val desk by viewModel.annotations.state.collectAsStateWithLifecycle()
    val opener = addressOpener()
    FullScreenPanelScreen(
        state = state,
        files = viewModel.files,
        desk = desk,
        onAction = { action ->
            when (action) {
                FullScreenPanelAction.Back -> {
                    onBack()
                }

                FullScreenPanelAction.SignIn -> {
                    onSignIn()
                }

                is FullScreenPanelAction.OpenQuery -> {
                    onOpenQuery(action.query)
                }

                is FullScreenPanelAction.ShowLogs -> {
                    onOpenLogs(action.logs)
                }

                FullScreenPanelAction.ApplyRange -> {
                    viewModel.applyRange()
                    onBack()
                }

                is FullScreenPanelAction.Own -> {
                    viewModel.handle(action)
                }

                is FullScreenPanelAction.OpenBrowser -> {
                    opener.open(ServerAddress(action.address))
                }

                is FullScreenPanelAction.UseList -> {
                    action.action.follow(onUseList, viewModel::permitFeed) { target ->
                        target.leave(uid = uid, onOpenDashboard = onOpenDashboard, onBack = onBack, opener = opener)
                    }
                }
            }
        },
        modifier = modifier,
    )
}

private fun FullScreenPanelViewModel.handle(action: FullScreenPanelAction.Own) {
    when (action) {
        FullScreenPanelAction.Refresh -> refresh()
        FullScreenPanelAction.ResetZoom -> resetZoom()
        is FullScreenPanelAction.Zoom -> zoomTo(action.range)
        is FullScreenPanelAction.Measure -> measure(samples = action.samples, width = action.width)
        is FullScreenPanelAction.Annotate -> annotations.handle(action.action)
    }
}

private fun ListingAction.follow(
    onUseList: (ListingAction.Leave) -> Unit,
    onPermitFeed: (String) -> Unit,
    onOpenLink: (ResolvedLink.Target) -> Unit,
) {
    when (this) {
        is ListingAction.OpenLink -> onOpenLink(link.target)
        is ListingAction.PermitFeed -> onPermitFeed(host)
        is ListingAction.Leave -> onUseList(this)
    }
}

/** A phone on its side has little height, so there the actions are in the bar at the top. */
@Composable
internal fun FullScreenPanelScreen(
    state: FullScreenPanelState,
    onAction: (FullScreenPanelAction) -> Unit,
    modifier: Modifier = Modifier,
    files: PanelFiles = PanelFiles.None,
    desk: DeskState = DeskState(),
) {
    val snackbars = remember { SnackbarHostState() }
    if (state is FullScreenPanelState.Content) {
        EventWindows(
            desk = desk,
            zone = state.zone,
            snackbars = snackbars,
            onSignIn = { onAction(FullScreenPanelAction.SignIn) },
            onAction = { onAction(FullScreenPanelAction.Annotate(it)) },
        )
    }
    BoxWithConstraints(modifier) {
        val isLow = maxHeight < LOW_WINDOW
        Scaffold(
            snackbarHost = { SnackbarHost(snackbars) },
            topBar = {
                SmallTopBar(
                    onBack = { onAction(FullScreenPanelAction.Back) },
                    time = (state as? FullScreenPanelState.Content)?.time,
                    actions = {
                        if (state is FullScreenPanelState.Content) {
                            PanelBarActions(
                                state,
                                hasZoomActions = isLow,
                                onAction,
                            )
                        }
                    },
                    title = { if (state is FullScreenPanelState.Content) PanelTitle(state) },
                )
            },
        ) { insets ->
            PanelOrState(
                state = state,
                files = files,
                hasActionsBelow = !isLow,
                onAction = onAction,
                modifier = Modifier.padding(insets).fillMaxSize(),
            )
        }
    }
}

@Composable
private fun PanelOrState(
    state: FullScreenPanelState,
    files: PanelFiles,
    hasActionsBelow: Boolean,
    onAction: (FullScreenPanelAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        FullScreenPanelState.Loading -> {
            LoadingState(modifier)
        }

        is FullScreenPanelState.Failed -> {
            ErrorState(
                error = state.error,
                onRetry = { onAction(FullScreenPanelAction.Refresh) },
                onSignIn = { onAction(FullScreenPanelAction.SignIn) },
                modifier = modifier,
            )
        }

        is FullScreenPanelState.Content -> {
            FullScreenPanel(
                state = state,
                files = files,
                hasActionsBelow = hasActionsBelow,
                onAction = onAction,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun PanelTitle(state: FullScreenPanelState.Content) {
    Text(state.panel.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@PreviewLightDark
@Composable
private fun FullScreenPanelScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        FullScreenPanelScreen(
            state = FullScreenPanelState.Failed(StackError.NotFound),
            onAction = {},
        )
    }
}
