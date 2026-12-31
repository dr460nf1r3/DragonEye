package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.chart.TableControl
import org.dr460nf1r3.dragoneye.core.chart.rememberTableControl
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.diagram.PanelFiles
import org.dr460nf1r3.dragoneye.core.logs.surrounding.LinePlace
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.SharedFile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.address.ServerAddress
import org.dr460nf1r3.dragoneye.core.ui.address.addressOpener
import org.dr460nf1r3.dragoneye.core.ui.layout.BarActions
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.navigation.ReportContent
import org.dr460nf1r3.dragoneye.core.ui.share.rememberSharing
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.dashboards.event.DeskState
import org.dr460nf1r3.dragoneye.feature.dashboards.event.EventWindows
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkedDashboards
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkedSheet
import org.dr460nf1r3.dragoneye.feature.dashboards.link.PointSheet
import org.dr460nf1r3.dragoneye.feature.dashboards.link.PointedValue
import org.dr460nf1r3.dragoneye.feature.dashboards.link.leave
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.ListingAction
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.FullScreenPanelKey

private val LOW_WINDOW = 480.dp

@Composable
internal fun FullScreenPanelRoute(
    key: FullScreenPanelKey,
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onOpenQuery: (PanelExpression) -> Unit,
    onOpenDashboard: (ResolvedLink.Target.OneDashboard) -> Unit,
    onOpenPanel: (PanelKey) -> Unit,
    onUseList: (ListingAction.Leave) -> Unit,
    onOpenLogs: (PanelLogs) -> Unit,
    onShowSurrounding: (LinePlace) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FullScreenPanelViewModel =
        hiltViewModel<FullScreenPanelViewModel, FullScreenPanelViewModel.Factory> { it.create(key) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReportContent(remember(state) { state.shown() })
    val desk by viewModel.annotations.state.collectAsStateWithLifecycle()
    val point by viewModel.touched.value.collectAsStateWithLifecycle()
    val linked by viewModel.linked.collectAsStateWithLifecycle()
    val opener = addressOpener()
    val follow = { action: FullScreenPanelAction ->
        when (action) {
            FullScreenPanelAction.Back -> {
                onBack()
            }

            FullScreenPanelAction.SignIn -> {
                onSignIn()
            }

            FullScreenPanelAction.ApplyRange -> {
                viewModel.applyRange()
                onBack()
            }

            is FullScreenPanelAction.OpenQuery -> {
                onOpenQuery(action.query)
            }

            is FullScreenPanelAction.ShowLogs -> {
                onOpenLogs(action.logs)
            }

            is FullScreenPanelAction.ShowSurrounding -> {
                onShowSurrounding(action.place)
            }

            is FullScreenPanelAction.OpenBrowser -> {
                opener.open(ServerAddress(action.address))
            }

            is FullScreenPanelAction.UseList -> {
                onUseList(action.action)
            }

            is FullScreenPanelAction.OpenLink -> {
                viewModel.follow(action.link)
                action.link.target.leave(uid = key.uid, onOpenDashboard = onOpenDashboard, opener = opener) {
                    action.panel?.let(onOpenPanel) ?: onBack()
                }
            }

            is FullScreenPanelAction.Own -> {
                viewModel.handle(action)
            }
        }
    }
    FullScreenPanelScreen(
        state = state,
        files = viewModel.files,
        desk = desk,
        onAction = follow,
        onSave = viewModel.save,
        modifier = modifier,
    )
    PanelSheets(point, linked, follow)
}

private fun FullScreenPanelViewModel.handle(action: FullScreenPanelAction.Own) {
    when (action) {
        FullScreenPanelAction.Refresh -> refresh()
        FullScreenPanelAction.ResetZoom -> resetZoom()
        is FullScreenPanelAction.Zoom -> zoomTo(action.range)
        is FullScreenPanelAction.Measure -> measure(samples = action.samples, width = action.width)
        is FullScreenPanelAction.Annotate -> annotations.handle(action.action)
        is FullScreenPanelAction.ShowPoint -> touched.show(action.point)
        FullScreenPanelAction.CloseLinks -> follow(null)
        is FullScreenPanelAction.PermitFeed -> permitFeed(action.host)
    }
}

@Composable
private fun PanelSheets(
    point: PointedValue?,
    linked: LinkedDashboards?,
    onAction: (FullScreenPanelAction) -> Unit,
) {
    if (point != null) {
        PointSheet(
            value = point,
            onOpen = { onAction(FullScreenPanelAction.OpenLink(it)) },
            onDismiss = { onAction(FullScreenPanelAction.CloseLinks) },
        )
    }
    if (linked != null) {
        LinkedSheet(
            linked = linked,
            onOpen = { onAction(FullScreenPanelAction.OpenLink(ResolvedLink(linked.title, it))) },
            onDismiss = { onAction(FullScreenPanelAction.CloseLinks) },
        )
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
    table: TableControl = rememberTableControl(),
    onSave: suspend (SharedFile) -> Outcome<String> = { Outcome.Failure(StackError.StorageFailed) },
) {
    val snackbars = remember { SnackbarHostState() }
    val sharing = rememberSharing<PanelShare>()
    if (state is FullScreenPanelState.Content) {
        EventWindows(
            desk = desk,
            zone = state.zone,
            snackbars = snackbars,
            onSignIn = { onAction(FullScreenPanelAction.SignIn) },
            onAction = { onAction(FullScreenPanelAction.Annotate(it)) },
        )
        PanelSharing(sharing = sharing, state = state, table = table, snackbars = snackbars, onSave = onSave)
    }
    BoxWithConstraints(modifier) {
        val isLow = maxHeight < LOW_WINDOW
        Scaffold(
            snackbarHost = { SnackbarHost(snackbars) },
            topBar = {
                val content = state as? FullScreenPanelState.Content
                ScreenTopBar(
                    title = content?.run { panel.title },
                    time = content?.time,
                    onBack = { onAction(FullScreenPanelAction.Back) },
                    actions =
                        content?.let { shown ->
                            panelActions(
                                state = shown,
                                onFilter = table::openFilters,
                                onShare = sharing::ask,
                                onAction = onAction,
                            )
                        } ?: BarActions(),
                    content = { if (isLow && content != null) ZoomActions(content, onAction) },
                )
            },
        ) { insets ->
            PanelOrState(
                state = state,
                files = files,
                table = table,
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
    table: TableControl,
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
                table = table,
                hasActionsBelow = hasActionsBelow,
                onAction = onAction,
                modifier = modifier,
            )
        }
    }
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
