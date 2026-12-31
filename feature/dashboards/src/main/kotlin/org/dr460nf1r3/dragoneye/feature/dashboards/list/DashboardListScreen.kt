package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.ui.choice.SearchField
import org.dr460nf1r3.dragoneye.core.ui.layout.BarAction
import org.dr460nf1r3.dragoneye.core.ui.layout.BarActions
import org.dr460nf1r3.dragoneye.core.ui.layout.BarMenu
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.layout.barScroll
import org.dr460nf1r3.dragoneye.core.ui.layout.rememberBarScroll
import org.dr460nf1r3.dragoneye.core.ui.layout.screenPadding
import org.dr460nf1r3.dragoneye.core.ui.navigation.SharedElements
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.state.MissingSetup
import org.dr460nf1r3.dragoneye.core.ui.state.Notice
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.withoutTop
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardOrigin
import java.time.Instant
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

@Composable
internal fun DashboardListRoute(
    onOpen: (uid: String, origin: DashboardOrigin) -> Unit,
    onOpenSettings: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    firstSearch: String = "",
    sharedElements: SharedElements? = null,
    notice: Notice? = null,
    menu: BarMenu? = null,
    viewModel: DashboardListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val search = rememberTextFieldState(firstSearch)
    LaunchedEffect(viewModel, search) { snapshotFlow { search.text.toString() }.collect(viewModel::search) }
    DashboardListScreen(
        state = state,
        search = search,
        actions =
            DashboardListActions(
                onOpen = onOpen,
                onOpenSettings = onOpenSettings,
                onSignIn = onSignIn,
                onRefresh = viewModel::refresh,
                onStar = viewModel::setStarred,
                onClearRecent = viewModel::clearRecent,
                onBack = onBack,
            ),
        sharedElements = sharedElements,
        notice = notice,
        menu = menu,
        modifier = modifier,
    )
}

internal data class DashboardListActions(
    val onOpen: (uid: String, origin: DashboardOrigin) -> Unit,
    val onOpenSettings: () -> Unit,
    val onSignIn: () -> Unit,
    val onRefresh: () -> Unit,
    val onStar: (uid: String, isStarred: Boolean) -> Unit,
    val onClearRecent: () -> Unit,
    /** Null for the list of the navigation bar, which has no screen before it. */
    val onBack: (() -> Unit)? = null,
)

/**
 * The [notice] is above the dashboards. A screen without a list has its own message, so the notice waits. The [menu]
 * is next to the settings in each state, because it can lead away from a stack that does not answer.
 */
@Composable
internal fun DashboardListScreen(
    state: DashboardListState,
    search: TextFieldState,
    actions: DashboardListActions,
    modifier: Modifier = Modifier,
    sharedElements: SharedElements? = null,
    notice: Notice? = null,
    menu: BarMenu? = null,
) {
    val scroll = rememberBarScroll()
    Scaffold(
        topBar = {
            ScreenTopBar(
                title = stringResource(R.string.dashboards_title),
                scroll = scroll,
                onBack = actions.onBack,
                time = (state as? DashboardListState.Content)?.time,
                menu = menu,
                actions = BarActions(listOf(settingsAction(actions.onOpenSettings))),
            )
        },
        modifier = modifier.barScroll(scroll),
    ) { insets ->
        when (state) {
            DashboardListState.Loading -> {
                LoadingState(Modifier.padding(insets))
            }

            DashboardListState.NoProfile -> {
                MissingSetup(
                    title = R.string.dashboards_no_profile,
                    explanation = R.string.dashboards_no_profile_hint,
                    onOpenSettings = actions.onOpenSettings,
                    modifier = Modifier.padding(insets),
                )
            }

            is DashboardListState.Failed -> {
                ErrorState(
                    error = state.error,
                    onRetry = actions.onRefresh,
                    onSignIn = actions.onSignIn,
                    modifier = Modifier.padding(insets),
                )
            }

            is DashboardListState.Content -> {
                SearchableGrid(
                    state = state,
                    search = search,
                    actions = actions,
                    insets = insets,
                    sharedElements = sharedElements,
                    notice = notice,
                )
            }
        }
    }
}

@Composable
private fun SearchableGrid(
    state: DashboardListState.Content,
    search: TextFieldState,
    actions: DashboardListActions,
    insets: PaddingValues,
    sharedElements: SharedElements?,
    notice: Notice?,
) {
    var unsaved by rememberSaveable { mutableStateOf<String?>(null) }
    val spacing = MaterialTheme.spacing
    val hasCard = state.hasNotice || notice != null
    val direction = LocalLayoutDirection.current
    val margins = screenPadding(insets)
    Column {
        SearchField(
            text = search,
            placeholder = stringResource(R.string.dashboards_search),
            modifier =
                Modifier.padding(
                    start = margins.calculateStartPadding(direction),
                    top = insets.calculateTopPadding() + spacing.contentTop,
                    end = margins.calculateEndPadding(direction),
                    bottom = if (hasCard) 0.dp else spacing.sectionGap - spacing.contentTop,
                ),
        )
        val explaining =
            actions.copy(
                onOpen = { uid, origin ->
                    if (state.savedStateOf(uid) == SavedState.Missing) unsaved = uid else actions.onOpen(uid, origin)
                },
            )
        DashboardGrid(
            state = state,
            actions = explaining,
            insets = insets.withoutTop(),
            sharedElements = sharedElements,
            notice = notice,
        )
    }
    unsaved?.let { uid ->
        NotSavedDialog(
            onOpen = {
                unsaved = null
                actions.onOpen(uid, DashboardOrigin.FOLDER)
            },
            onDismiss = { unsaved = null },
        )
    }
}

@Composable
@ReadOnlyComposable
private fun settingsAction(onClick: () -> Unit) =
    BarAction.Button(stringResource(R.string.dashboards_settings), Icons.drawable.ui_settings, onClick)

@PreviewLightDark
@Composable
private fun DashboardListScreenPreview() {
    val node = DashboardSummary(uid = "n", title = "Node", folder = "Linux", tags = listOf("os"), isStarred = true)
    DragonEyeTheme(isMotionRemoved = false) {
        DashboardListScreen(
            state =
                DashboardListState.Content(
                    starred = listOf(node),
                    folders = listOf(DashboardFolder("Linux", listOf(node))),
                    isFiltered = false,
                    isRefreshing = false,
                    problem = null,
                    time = DataTime(Instant.EPOCH),
                ),
            search = rememberTextFieldState(),
            actions =
                DashboardListActions(
                    onOpen = { _, _ -> },
                    onOpenSettings = {},
                    onSignIn = {},
                    onRefresh = {},
                    onStar = { _, _ -> },
                    onClearRecent = {},
                ),
        )
    }
}
