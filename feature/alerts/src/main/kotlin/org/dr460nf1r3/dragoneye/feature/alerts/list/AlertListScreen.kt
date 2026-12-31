package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.ui.layout.BarMenu
import org.dr460nf1r3.dragoneye.core.ui.layout.barScroll
import org.dr460nf1r3.dragoneye.core.ui.layout.closeOnBack
import org.dr460nf1r3.dragoneye.core.ui.layout.rememberBarScroll
import org.dr460nf1r3.dragoneye.core.ui.navigation.ReportContent
import org.dr460nf1r3.dragoneye.core.ui.navigation.SharedElements
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.state.MissingSetup
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionEvent
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionFeedback
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertLinks
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import java.time.Instant
import java.time.ZoneId

@Composable
internal fun AlertListRoute(
    key: AlertListKey,
    onBack: () -> Unit,
    links: AlertLinks,
    modifier: Modifier = Modifier,
    menu: BarMenu? = null,
    sharedElements: SharedElements? = null,
    viewModel: AlertListViewModel =
        hiltViewModel<AlertListViewModel, AlertListViewModel.Factory> { it.create(key.filter) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReportContent(remember(state) { state.shown() })
    val running by viewModel.actions.collectAsStateWithLifecycle()
    AlertListScreen(
        state = state,
        running = running,
        actions =
            AlertListActions(
                onBack = onBack.takeUnless { key.isOfNavigationBar },
                links = links,
                onRefresh = viewModel::refresh,
                onChoose = viewModel::choose,
                onSelect = viewModel::select,
                onEvent = viewModel::handle,
            ),
        menu = menu,
        modifier = modifier,
        sharedElements = sharedElements,
    )
}

internal data class AlertListActions(
    /** Null for the list of the navigation bar, which has no screen before it. */
    val onBack: (() -> Unit)? = null,
    val links: AlertLinks = AlertLinks(),
    val onRefresh: () -> Unit = {},
    val onChoose: (ListChoice) -> Unit = {},
    /** Gets the keys of all rows that are selected then. */
    val onSelect: (Set<String>) -> Unit = {},
    val onEvent: (ActionEvent) -> Unit = {},
)

@Composable
internal fun AlertListScreen(
    state: AlertListState,
    running: ActionState,
    actions: AlertListActions,
    modifier: Modifier = Modifier,
    menu: BarMenu? = null,
    sharedElements: SharedElements? = null,
    zone: ZoneId = deviceZone(),
) {
    val scroll = rememberBarScroll()
    val snackbars = remember { SnackbarHostState() }
    val content = state as? AlertListState.Content
    val time = ShownTime(now = content?.run { loaded.maxOfOrNull { it.now } } ?: Instant.EPOCH, zone = zone)
    val isSelecting = content?.selection.orEmpty().isNotEmpty()
    closeOnBack(isOpen = isSelecting, onClose = { actions.onSelect(emptySet()) })
    Scaffold(
        topBar = {
            AlertListBar(content = content, actions = actions, scroll = scroll, menu = menu)
        },
        snackbarHost = { SnackbarHost(snackbars) },
        floatingActionButton = {
            if (content != null && isSelecting) SelectionToolbar(content, running, actions.onEvent)
        },
        floatingActionButtonPosition = FabPosition.Center,
        modifier = modifier.barScroll(scroll),
    ) { insets ->
        AlertListBody(
            state = state,
            running = running,
            time = time,
            actions = actions,
            insets = insets,
            sharedElements = sharedElements,
        )
    }
    ActionFeedback(
        state = running,
        snackbars = snackbars,
        time = time,
        onEvent = actions.onEvent,
        onSignIn = actions.links.onOpenProfile,
        onEditNewSilence = actions.links.onEditNewSilence,
    )
}

@Composable
private fun AlertListBody(
    state: AlertListState,
    running: ActionState,
    time: ShownTime,
    actions: AlertListActions,
    insets: PaddingValues,
    sharedElements: SharedElements?,
) {
    val inset = Modifier.padding(insets)
    when (state) {
        AlertListState.Loading -> {
            LoadingState(inset)
        }

        AlertListState.NoProfile -> {
            MissingSetup(
                title = R.string.alerts_no_profile,
                explanation = R.string.alerts_no_profile_hint,
                onOpenSettings = actions.links.common.onOpenSettings,
                modifier = inset,
            )
        }

        AlertListState.NoAlertmanager -> {
            MissingSetup(
                title = R.string.alerts_no_alertmanager,
                explanation = R.string.alerts_no_alertmanager_hint,
                onOpenSettings = actions.links.common.onOpenSettings,
                modifier = inset,
            )
        }

        is AlertListState.Failed -> {
            ErrorState(
                error = state.error,
                onRetry = actions.onRefresh,
                onSignIn = actions.links.common.onSignIn,
                modifier = inset,
            )
        }

        is AlertListState.Content -> {
            AlertList(
                state = state,
                running = running,
                time = time,
                actions = actions,
                insets = insets,
                sharedElements = sharedElements,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun AlertListScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        AlertListScreen(state = AlertListState.NoAlertmanager, running = ActionState(), actions = AlertListActions())
    }
}
