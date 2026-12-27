package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.navigation3.LocalListDetailSceneScope
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.navigation.BackButton
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.dashboards.component.SharedElements
import org.dr460nf1r3.dragoneye.feature.dashboards.component.SharedKey
import org.dr460nf1r3.dragoneye.feature.dashboards.component.StarButton
import org.dr460nf1r3.dragoneye.feature.dashboards.component.sharedWith
import org.dr460nf1r3.dragoneye.feature.dashboards.component.withoutBottom
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkedDashboards
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkedSheet
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.time.TimeSheet
import org.dr460nf1r3.dragoneye.feature.dashboards.variable.VariableSheet
import java.time.Instant
import java.time.ZoneOffset

private val TOOLBAR_SPACE = 96.dp

@Composable
internal fun DashboardRoute(
    key: DashboardKey,
    onBack: () -> Unit,
    onOpenPanel: (PanelKey) -> Unit,
    onOpenDashboard: (ResolvedLink.Target.OneDashboard) -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    sharedElements: SharedElements? = null,
    viewModel: DashboardViewModel =
        hiltViewModel<DashboardViewModel, DashboardViewModel.Factory> { it.create(key) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val linked by viewModel.linked.collectAsStateWithLifecycle()
    val browser = LocalUriHandler.current
    DashboardScreen(
        state = state,
        linked = linked,
        onBack = onBack,
        onAction = { action ->
            viewModel.handle(action)
            if (action is DashboardAction.OpenPanel) onOpenPanel(action.key)
            if (action is DashboardAction.OpenLink) action.link.target.open(key.uid, onOpenDashboard, browser)
            if (action == DashboardAction.SignIn) onSignIn()
        },
        sharedPanel = { original, panel ->
            original.sharedWith(sharedElements, SharedKey.PanelCard(uid = key.uid, panel = panel.value))
        },
        modifier = modifier,
    )
}

private fun DashboardViewModel.handle(action: DashboardAction) {
    when (action) {
        DashboardAction.Refresh -> refresh()
        is DashboardAction.Star -> setStarred(action.isStarred)
        is DashboardAction.ToggleRow -> toggleRow(action.key)
        is DashboardAction.ShowWindow -> show(action.window)
        is DashboardAction.RefreshEvery -> refreshEvery(action.interval)
        is DashboardAction.ChooseValue -> choose(action.variable, action.value)
        is DashboardAction.ShowPanel -> showPanel(action.key, action.width)
        is DashboardAction.OpenLink -> follow(action.link)
        DashboardAction.CloseLink -> follow(null)
        is DashboardAction.OpenPanel, DashboardAction.SignIn -> Unit
    }
}

// The view model follows the other links itself, because they do not leave the screen.
private fun ResolvedLink.Target.open(
    uid: String,
    onOpenDashboard: (ResolvedLink.Target.OneDashboard) -> Unit,
    browser: UriHandler,
) {
    when (this) {
        is ResolvedLink.Target.Browser -> browser.openUri(url)
        is ResolvedLink.Target.OneDashboard -> if (this.uid != uid) onOpenDashboard(this)
        is ResolvedLink.Target.Dashboards -> Unit
    }
}

@Composable
internal fun DashboardScreen(
    state: DashboardState,
    onBack: () -> Unit,
    onAction: (DashboardAction) -> Unit,
    modifier: Modifier = Modifier,
    linked: LinkedDashboards? = null,
    sharedPanel: @Composable (Modifier, PanelKey) -> Modifier = { original, _ -> original },
) {
    val scroll = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val isNextToList = LocalListDetailSceneScope.current != null
    Scaffold(
        topBar = {
            TopAppBar(
                title = { if (state is DashboardState.Content) Title(state.title) },
                navigationIcon = { if (!isNextToList) BackButton(onBack) },
                actions = {
                    if (state is DashboardState.Content) {
                        StarButton(state.title, state.isStarred, onStar = { onAction(DashboardAction.Star(it)) })
                    }
                },
                scrollBehavior = scroll,
            )
        },
        modifier = modifier.nestedScroll(scroll.nestedScrollConnection),
    ) { insets ->
        when (state) {
            DashboardState.Loading -> {
                LoadingState(Modifier.padding(insets))
            }

            is DashboardState.Failed -> {
                ErrorState(
                    error = state.error,
                    onRetry = { onAction(DashboardAction.Refresh) },
                    onSignIn = { onAction(DashboardAction.SignIn) },
                    modifier = Modifier.padding(insets),
                )
            }

            is DashboardState.Content -> {
                Dashboard(state = state, onAction = onAction, insets = insets, sharedPanel = sharedPanel)
                if (linked != null) {
                    LinkedSheet(
                        linked = linked,
                        onOpen = { target -> onAction(DashboardAction.OpenLink(ResolvedLink(linked.title, target))) },
                        onDismiss = { onAction(DashboardAction.CloseLink) },
                    )
                }
            }
        }
    }
}

@Composable
private fun Title(text: String) {
    Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun Dashboard(
    state: DashboardState.Content,
    onAction: (DashboardAction) -> Unit,
    insets: PaddingValues,
    sharedPanel: @Composable (Modifier, PanelKey) -> Modifier,
) {
    var isTimeOpen by rememberSaveable { mutableStateOf(false) }
    var openVariable by rememberSaveable { mutableStateOf<String?>(null) }
    val pull = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { onAction(DashboardAction.Refresh) },
        state = pull,
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = pull,
                isRefreshing = state.isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
        modifier = Modifier.padding(insets.withoutBottom()).fillMaxSize(),
    ) {
        val bottom = insets.calculateBottomPadding()
        DashboardPanels(
            state = state,
            onAction = onAction,
            onOpenVariable = { openVariable = it },
            insets = PaddingValues(top = 8.dp, bottom = bottom + TOOLBAR_SPACE),
            sharedPanel = sharedPanel,
        )
        DashboardToolbar(
            state = state,
            onOpenTime = { isTimeOpen = true },
            onAction = onAction,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = bottom + FloatingToolbarDefaults.ScreenOffset),
        )
    }
    if (isTimeOpen) {
        TimeSheet(
            window = state.window,
            period = state.period,
            zone = state.zone,
            onChoose = { window ->
                isTimeOpen = false
                onAction(DashboardAction.ShowWindow(window))
            },
            onDismiss = { isTimeOpen = false },
        )
    }
    state.variables.find { it.variable.name == openVariable }?.let { variable ->
        VariableSheet(
            variable = variable,
            onChoose = { value ->
                openVariable = null
                onAction(DashboardAction.ChooseValue(variable.variable.name, value))
            },
            onDismiss = { openVariable = null },
        )
    }
}

@PreviewLightDark
@Composable
private fun DashboardScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        DashboardScreen(
            state =
                DashboardState.Content(
                    title = "Node overview",
                    isStarred = true,
                    window = TimeWindow(from = "now-6h", to = "now"),
                    period = TimeRange(start = Instant.EPOCH, end = Instant.EPOCH.plusSeconds(3600)),
                    refresh = null,
                    zone = ZoneOffset.UTC,
                    variables = emptyList(),
                    links = emptyList(),
                    rows = listOf(PanelRow(key = "0", title = "CPU", isCollapsed = true, panels = emptyList())),
                    results = emptyMap(),
                    snapshot = null,
                    problem = null,
                    isRefreshing = false,
                ),
            onBack = {},
            onAction = {},
        )
    }
}
