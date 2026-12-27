package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.layout.OverflowMenu
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.navigation.SharedElements
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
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
    onOpen: (Fingerprint) -> Unit,
    onBack: () -> Unit,
    links: AlertLinks,
    modifier: Modifier = Modifier,
    sharedElements: SharedElements? = null,
    viewModel: AlertListViewModel =
        hiltViewModel<AlertListViewModel, AlertListViewModel.Factory> { it.create(key.matchers) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val running by viewModel.actions.collectAsStateWithLifecycle()
    val hasHistory by viewModel.hasHistory.collectAsStateWithLifecycle()
    AlertListScreen(
        state = state,
        running = running,
        hasHistory = hasHistory,
        actions =
            AlertListActions(
                onOpen = onOpen,
                onBack = onBack.takeIf { key.matchers.isNotEmpty() },
                links = links,
                onRefresh = viewModel::refresh,
                onChoose = viewModel::choose,
                onEvent = viewModel::handle,
            ),
        modifier = modifier,
        sharedElements = sharedElements,
    )
}

internal data class AlertListActions(
    val onOpen: (Fingerprint) -> Unit = {},
    /** Null for the list of the navigation bar, which has no screen before it. */
    val onBack: (() -> Unit)? = null,
    val links: AlertLinks = AlertLinks(),
    val onRefresh: () -> Unit = {},
    val onChoose: (ListChoice) -> Unit = {},
    val onEvent: (ActionEvent) -> Unit = {},
)

@Composable
internal fun AlertListScreen(
    state: AlertListState,
    running: ActionState,
    actions: AlertListActions,
    modifier: Modifier = Modifier,
    hasHistory: Boolean = false,
    sharedElements: SharedElements? = null,
    zone: ZoneId = deviceZone(),
) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val snackbars = remember { SnackbarHostState() }
    val content = state as? AlertListState.Content
    val time = ShownTime(now = content?.run { loaded.now } ?: Instant.EPOCH, zone = zone)
    Scaffold(
        topBar = {
            ScreenTopBar(
                title = stringResource(R.string.alerts_title),
                scrollBehavior = scroll,
                onBack = actions.onBack,
            ) {
                if (content != null) FilterButton(content, actions.onChoose)
                LinkButtons(hasSilences = state.hasSilences, hasHistory = hasHistory, links = actions.links)
            }
        },
        snackbarHost = { SnackbarHost(snackbars) },
        modifier = modifier.nestedScroll(scroll.nestedScrollConnection),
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
        onSignIn = actions.links.common.onSignIn,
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
            Missing(
                title = R.string.alerts_no_profile,
                hint = R.string.alerts_no_profile_hint,
                onOpenSettings = actions.links.common.onOpenSettings,
                modifier = inset,
            )
        }

        AlertListState.NoAlertmanager -> {
            Missing(
                title = R.string.alerts_no_alertmanager,
                hint = R.string.alerts_no_alertmanager_hint,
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

@Composable
private fun FilterButton(
    state: AlertListState.Content,
    onChoose: (ListChoice) -> Unit,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    BarButton(icon = R.drawable.alerts_filter, description = R.string.alerts_filter, onClick = { isOpen = true })
    if (isOpen) FilterSheet(state, onChoose, onDismiss = { isOpen = false })
}

private val AlertListState.hasSilences: Boolean
    get() = this != AlertListState.NoProfile && this != AlertListState.NoAlertmanager

@Composable
private fun LinkButtons(
    hasSilences: Boolean,
    hasHistory: Boolean,
    links: AlertLinks,
) {
    if (hasSilences) {
        BarButton(
            icon = R.drawable.alerts_silence,
            description = R.string.alerts_silences,
            onClick = links.onOpenSilences,
        )
    }
    if (hasHistory) {
        BarButton(
            icon = R.drawable.alerts_history,
            description = R.string.alerts_history,
            onClick = { links.onOpenHistory(null) },
        )
    }
    OverflowMenu(
        Menu(
            listOf(
                Menu.Entry(stringResource(R.string.alerts_stack_health), links.common.onOpenStackHealth),
                Menu.Entry(stringResource(R.string.alerts_settings), links.common.onOpenSettings),
            ),
        ),
    )
}

@Composable
private fun BarButton(
    icon: Int,
    description: Int,
    onClick: () -> Unit,
) {
    IconButton(onClick) { Icon(painterResource(icon), stringResource(description)) }
}

@Composable
private fun Missing(
    title: Int,
    hint: Int,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmptyState(title = stringResource(title), explanation = stringResource(hint), modifier = modifier) {
        Button(onOpenSettings) { Text(stringResource(R.string.alerts_open_settings)) }
    }
}

@PreviewLightDark
@Composable
private fun AlertListScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        AlertListScreen(state = AlertListState.NoAlertmanager, running = ActionState(), actions = AlertListActions())
    }
}
