package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.adaptive.navigation3.LocalListDetailSceneScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.chart.time.TimeSheet
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.diagram.PanelFiles
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.address.addressOpener
import org.dr460nf1r3.dragoneye.core.ui.layout.BarActions
import org.dr460nf1r3.dragoneye.core.ui.layout.FLOATING_BAR_HEIGHT
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.layout.RefreshBox
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.layout.barScroll
import org.dr460nf1r3.dragoneye.core.ui.layout.rememberHidingBarScroll
import org.dr460nf1r3.dragoneye.core.ui.layout.screenPadding
import org.dr460nf1r3.dragoneye.core.ui.navigation.ReportContent
import org.dr460nf1r3.dragoneye.core.ui.navigation.SharedElements
import org.dr460nf1r3.dragoneye.core.ui.navigation.sharedWith
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.variableview.VariableEvent
import org.dr460nf1r3.dragoneye.core.variableview.VariableLookup
import org.dr460nf1r3.dragoneye.core.variableview.VariableSheet
import org.dr460nf1r3.dragoneye.core.variableview.rememberVariablePages
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.SharedKey
import org.dr460nf1r3.dragoneye.feature.dashboards.component.starAction
import org.dr460nf1r3.dragoneye.feature.dashboards.event.AnnotationNoticeEffect
import org.dr460nf1r3.dragoneye.feature.dashboards.event.AnnotationsSheet
import org.dr460nf1r3.dragoneye.feature.dashboards.event.EventSettings
import org.dr460nf1r3.dragoneye.feature.dashboards.event.summary
import org.dr460nf1r3.dragoneye.feature.dashboards.event.worst
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkedDashboards
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkedSheet
import org.dr460nf1r3.dragoneye.feature.dashboards.link.leave
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.ListingAction
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import java.time.Instant
import java.time.ZoneOffset

@Composable
internal fun DashboardRoute(
    key: DashboardKey,
    onBack: () -> Unit,
    onOpenPanel: (PanelKey) -> Unit,
    onOpenDashboard: (ResolvedLink.Target.OneDashboard) -> Unit,
    onSignIn: () -> Unit,
    onUseList: (ListingAction.Leave) -> Unit,
    modifier: Modifier = Modifier,
    sharedElements: SharedElements? = null,
    viewModel: DashboardViewModel =
        hiltViewModel<DashboardViewModel, DashboardViewModel.Factory> { it.create(key) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReportContent(remember(state, key.uid) { state.shown(key.uid) })
    val linked by viewModel.linked.collectAsStateWithLifecycle()
    val notice by viewModel.annotationResults.notice.collectAsStateWithLifecycle()
    val opener = addressOpener()
    val snackbars = remember { SnackbarHostState() }
    AnnotationNoticeEffect(
        notice = notice,
        snackbars = snackbars,
        onUndo = viewModel.annotationResults::undo,
        onConsume = viewModel.annotationResults::consume,
    )
    DashboardScreen(
        state = state,
        lookup = viewModel.variables,
        files = viewModel.files,
        linked = linked,
        snackbars = snackbars,
        onBack = onBack,
        onAction = { action ->
            viewModel.handle(action)
            if (action is DashboardAction.OpenPanel) onOpenPanel(action.key)
            if (action is DashboardAction.OpenLink) {
                action.link.target.leave(key.uid, onOpenDashboard, opener) { action.panel?.let(onOpenPanel) }
            }
            if (action is DashboardAction.UseList) onUseList(action.action)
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
        is DashboardAction.View -> change(action)
        is DashboardAction.ShowPanel -> showPanel(action.key, action.width)
        is DashboardAction.OpenLink, DashboardAction.CloseLink -> follow((action as? DashboardAction.OpenLink)?.link)
        is DashboardAction.ChangeEvents -> events.handle(action.action)
        is DashboardAction.PermitFeed -> permitFeed(action.host)
        is DashboardAction.OpenPanel, is DashboardAction.UseList, DashboardAction.SignIn -> Unit
    }
}

private fun DashboardViewModel.change(action: DashboardAction.View) {
    when (action) {
        is DashboardAction.ShowWindow -> show(action.window)
        is DashboardAction.RefreshEvery -> refreshEvery(action.interval)
        is DashboardAction.ShowTab -> showTab(parent = action.parent, tab = action.tab)
        is DashboardAction.ChangeVariables -> handle(action.event)
    }
}

private fun DashboardViewModel.handle(event: VariableEvent) {
    when (event) {
        is VariableEvent.Choose -> variables.choose(event.variable, event.value)
        VariableEvent.Reset -> variables.reset()
        VariableEvent.Retry -> variables.retry()
    }
}

@Composable
internal fun DashboardScreen(
    state: DashboardState,
    lookup: VariableLookup,
    onBack: () -> Unit,
    onAction: (DashboardAction) -> Unit,
    modifier: Modifier = Modifier,
    files: PanelFiles = PanelFiles.None,
    linked: LinkedDashboards? = null,
    snackbars: SnackbarHostState = remember { SnackbarHostState() },
    sharedPanel: @Composable (Modifier, PanelKey) -> Modifier = { original, _ -> original },
) {
    val page = rememberLazyListState()
    val scroll = rememberHidingBarScroll()
    val isNextToList = LocalListDetailSceneScope.current != null
    var areAnnotationsOpen by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        snackbarHost = { SnackbarAboveToolbar(snackbars) },
        topBar = {
            ScreenTopBar(
                title = (state as? DashboardState.Content)?.title,
                scroll = scroll,
                time = (state as? DashboardState.Content)?.time,
                onBack = onBack.takeUnless { isNextToList },
                actions =
                    dashboardActions(
                        state = state as? DashboardState.Content,
                        onStar = { onAction(DashboardAction.Star(it)) },
                        onOpenAnnotations = { areAnnotationsOpen = true },
                    ),
            )
        },
        modifier = modifier.barScroll(scroll),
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
                Dashboard(
                    state = state,
                    page = page,
                    lookup = lookup,
                    files = files,
                    onAction = onAction,
                    insets = insets,
                    sharedPanel = sharedPanel,
                )
                if (areAnnotationsOpen && state.eventSettings != null) {
                    AnnotationsSheet(
                        settings = state.eventSettings,
                        onAction = { onAction(DashboardAction.ChangeEvents(it)) },
                        onDismiss = { areAnnotationsOpen = false },
                    )
                }
                Linked(linked, onAction)
            }
        }
    }
}

@Composable
private fun Linked(
    linked: LinkedDashboards?,
    onAction: (DashboardAction) -> Unit,
) {
    if (linked != null) {
        LinkedSheet(
            linked = linked,
            onOpen = { target -> onAction(DashboardAction.OpenLink(ResolvedLink(linked.title, target))) },
            onDismiss = { onAction(DashboardAction.CloseLink) },
        )
    }
}

@Composable
private fun SnackbarAboveToolbar(snackbars: SnackbarHostState) {
    Column(Modifier.padding(bottom = MaterialTheme.spacing.screenMargin)) {
        SnackbarHost(snackbars)
        Box(Modifier.height(FLOATING_BAR_HEIGHT))
    }
}

@Composable
@ReadOnlyComposable
private fun dashboardActions(
    state: DashboardState.Content?,
    onStar: (Boolean) -> Unit,
    onOpenAnnotations: () -> Unit,
): BarActions =
    BarActions(
        icons = listOfNotNull(state?.run { starAction(title, isStarred, onStar) }),
        entries = listOfNotNull(state?.eventSettings?.let { annotationsEntry(it, onOpenAnnotations) }),
    )

@Composable
@ReadOnlyComposable
private fun annotationsEntry(
    settings: EventSettings,
    onOpen: () -> Unit,
): Menu.Entry {
    val description = stringResource(settings.notices.summary)
    return Menu.Entry(
        label = stringResource(R.string.dashboards_annotations),
        onClick = onOpen,
        mark = settings.notices.worst?.let { Menu.Mark(it, description) },
        icon = R.drawable.dashboards_annotations,
    )
}

@Composable
private fun Dashboard(
    state: DashboardState.Content,
    page: LazyListState,
    lookup: VariableLookup,
    files: PanelFiles,
    onAction: (DashboardAction) -> Unit,
    insets: PaddingValues,
    sharedPanel: @Composable (Modifier, PanelKey) -> Modifier,
) {
    var isTimeOpen by rememberSaveable { mutableStateOf(false) }
    val pages = rememberVariablePages()
    RefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { onAction(DashboardAction.Refresh) },
        insets = insets,
    ) {
        val margin = MaterialTheme.spacing.screenMargin
        val bottom = insets.calculateBottomPadding()
        DashboardPanels(
            state = state,
            files = files,
            onAction = onAction,
            onOpenVariable = pages::open,
            scroll = page,
            margins = screenPadding(insets, buttonHeight = FLOATING_BAR_HEIGHT),
            sharedPanel = sharedPanel,
        )
        DashboardToolbar(
            state = state,
            onOpenTime = { isTimeOpen = true },
            onAction = onAction,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = margin, end = margin, bottom = bottom + margin),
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
    VariableSheet(
        pages = pages,
        source = state.variableSource(),
        lookup = lookup,
        onEvent = { onAction(DashboardAction.ChangeVariables(it)) },
        onSignIn = { onAction(DashboardAction.SignIn) },
        readOnlyReason = state.readOnlyReason(),
    )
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
                    time = null,
                    problem = null,
                    isRefreshing = false,
                ),
            lookup = VariableLookup.None,
            onBack = {},
            onAction = {},
        )
    }
}
