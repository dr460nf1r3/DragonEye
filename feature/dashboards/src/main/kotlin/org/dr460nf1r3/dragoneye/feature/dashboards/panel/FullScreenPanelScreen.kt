package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.diagram.PanelFiles
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.address.confirmedOpener
import org.dr460nf1r3.dragoneye.core.ui.layout.SmallTopBar
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkedDashboards
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkedSheet
import org.dr460nf1r3.dragoneye.feature.dashboards.link.PointSheet
import org.dr460nf1r3.dragoneye.feature.dashboards.link.PointedValue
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
    modifier: Modifier = Modifier,
    viewModel: FullScreenPanelViewModel =
        hiltViewModel<FullScreenPanelViewModel, FullScreenPanelViewModel.Factory> { it.create(uid, panel) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val point by viewModel.point.collectAsStateWithLifecycle()
    val linked by viewModel.linked.collectAsStateWithLifecycle()
    val openPage = confirmedOpener()
    val leave = { target: ResolvedLink.Target ->
        target.leave(uid = uid, onOpenDashboard = onOpenDashboard, onOpenPage = openPage, onStay = onBack)
    }
    val follow = { action: FullScreenPanelAction ->
        viewModel.handle(action)
        when (action) {
            FullScreenPanelAction.Back, FullScreenPanelAction.ApplyRange -> onBack()
            FullScreenPanelAction.SignIn -> onSignIn()
            is FullScreenPanelAction.OpenQuery -> onOpenQuery(action.query)
            is FullScreenPanelAction.OpenLink -> leave(action.link.target)
            is FullScreenPanelAction.OpenBrowser -> openPage(action.address)
            is FullScreenPanelAction.UseList -> onUseList(action.action)
            FullScreenPanelAction.Refresh, FullScreenPanelAction.ResetZoom, FullScreenPanelAction.CloseLinks -> Unit
            is FullScreenPanelAction.Zoom, is FullScreenPanelAction.Measure -> Unit
            is FullScreenPanelAction.ShowPoint, is FullScreenPanelAction.PermitFeed -> Unit
        }
    }
    FullScreenPanelScreen(state = state, onAction = follow, modifier = modifier, files = viewModel.files)
    PanelSheets(point, linked, follow)
}

private fun FullScreenPanelViewModel.handle(action: FullScreenPanelAction) {
    when (action) {
        FullScreenPanelAction.Refresh -> refresh()

        FullScreenPanelAction.ResetZoom -> resetZoom()

        FullScreenPanelAction.ApplyRange -> applyRange()

        is FullScreenPanelAction.Zoom -> zoomTo(action.range)

        is FullScreenPanelAction.Measure -> measure(action.samples)

        is FullScreenPanelAction.ShowPoint -> show(action.point)

        is FullScreenPanelAction.OpenLink -> follow(action.link)

        FullScreenPanelAction.CloseLinks -> follow(null)

        is FullScreenPanelAction.PermitFeed -> permitFeed(action.host)

        FullScreenPanelAction.Back,
        FullScreenPanelAction.SignIn,
        is FullScreenPanelAction.OpenQuery,
        is FullScreenPanelAction.OpenBrowser,
        is FullScreenPanelAction.UseList,
        -> Unit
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
) {
    BoxWithConstraints(modifier) {
        val isLow = maxHeight < LOW_WINDOW
        Scaffold(
            topBar = {
                SmallTopBar(
                    onBack = { onAction(FullScreenPanelAction.Back) },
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
