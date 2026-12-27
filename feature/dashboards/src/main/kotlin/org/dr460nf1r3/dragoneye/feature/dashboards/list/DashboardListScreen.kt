package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.SearchField
import org.dr460nf1r3.dragoneye.feature.dashboards.component.SharedElements
import org.dr460nf1r3.dragoneye.feature.dashboards.component.withoutBottom

@Composable
internal fun DashboardListRoute(
    onOpen: (uid: String) -> Unit,
    onOpenSettings: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    sharedElements: SharedElements? = null,
    viewModel: DashboardListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val search = rememberTextFieldState()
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
            ),
        sharedElements = sharedElements,
        modifier = modifier,
    )
}

internal data class DashboardListActions(
    val onOpen: (uid: String) -> Unit,
    val onOpenSettings: () -> Unit,
    val onSignIn: () -> Unit,
    val onRefresh: () -> Unit,
    val onStar: (uid: String, isStarred: Boolean) -> Unit,
)

@Composable
internal fun DashboardListScreen(
    state: DashboardListState,
    search: TextFieldState,
    actions: DashboardListActions,
    modifier: Modifier = Modifier,
    sharedElements: SharedElements? = null,
) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text(stringResource(R.string.dashboards_title)) },
                actions = { SettingsButton(actions.onOpenSettings) },
                scrollBehavior = scroll,
            )
        },
        modifier = modifier.nestedScroll(scroll.nestedScrollConnection),
    ) { insets ->
        when (state) {
            DashboardListState.Loading -> {
                LoadingState(Modifier.padding(insets))
            }

            DashboardListState.NoProfile -> {
                NoProfile(actions.onOpenSettings, Modifier.padding(insets))
            }

            is DashboardListState.Failed -> {
                ErrorState(
                    error = state.error,
                    onRetry = actions.onRefresh,
                    onSignIn = actions.onSignIn,
                    modifier = Modifier.padding(insets),
                )
            }

            is DashboardListState.Offline -> {
                OfflineDashboards(state = state, actions = actions, insets = insets, sharedElements = sharedElements)
            }

            is DashboardListState.Content -> {
                Column(Modifier.padding(insets.withoutBottom())) {
                    SearchField(
                        text = search,
                        placeholder = stringResource(R.string.dashboards_search),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    DashboardGrid(
                        state = state,
                        actions = actions,
                        insets = PaddingValues(bottom = insets.calculateBottomPadding()),
                        sharedElements = sharedElements,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.dashboards_settings),
            contentDescription = stringResource(R.string.dashboards_settings),
        )
    }
}

@Composable
private fun NoProfile(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmptyState(
        title = stringResource(R.string.dashboards_no_profile),
        explanation = stringResource(R.string.dashboards_no_profile_hint),
        modifier = modifier,
    ) {
        Button(onClick = onOpenSettings) { Text(stringResource(R.string.dashboards_open_settings)) }
    }
}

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
                ),
            search = rememberTextFieldState(),
            actions =
                DashboardListActions(
                    onOpen = {},
                    onOpenSettings = {},
                    onSignIn = {},
                    onRefresh = {},
                    onStar = { _, _ -> },
                ),
        )
    }
}
