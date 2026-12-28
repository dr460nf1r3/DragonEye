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
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.layout.SmallTopBar
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.dashboards.event.DeskState
import org.dr460nf1r3.dragoneye.feature.dashboards.event.EventWindows

private val LOW_WINDOW = 480.dp

@Composable
internal fun FullScreenPanelRoute(
    uid: String,
    panel: String,
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onOpenQuery: (PanelExpression) -> Unit,
    onOpenLogs: (PanelLogs) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FullScreenPanelViewModel =
        hiltViewModel<FullScreenPanelViewModel, FullScreenPanelViewModel.Factory> { it.create(uid, panel) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val desk by viewModel.annotations.state.collectAsStateWithLifecycle()
    FullScreenPanelScreen(
        state = state,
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

                FullScreenPanelAction.Refresh -> {
                    viewModel.refresh()
                }

                FullScreenPanelAction.ResetZoom -> {
                    viewModel.resetZoom()
                }

                FullScreenPanelAction.ApplyRange -> {
                    viewModel.applyRange()
                    onBack()
                }

                is FullScreenPanelAction.Zoom -> {
                    viewModel.zoomTo(action.range)
                }

                is FullScreenPanelAction.Measure -> {
                    viewModel.measure(pixels = action.pixels, width = action.width)
                }

                is FullScreenPanelAction.Annotate -> {
                    viewModel.annotations.handle(action.action)
                }
            }
        },
        modifier = modifier,
    )
}

/** A phone on its side has little height, so there the actions are in the bar at the top. */
@Composable
internal fun FullScreenPanelScreen(
    state: FullScreenPanelState,
    onAction: (FullScreenPanelAction) -> Unit,
    modifier: Modifier = Modifier,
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
            FullScreenPanel(state = state, hasActionsBelow = hasActionsBelow, onAction = onAction, modifier = modifier)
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
