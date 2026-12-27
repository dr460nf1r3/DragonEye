package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.ProblemBanner
import org.dr460nf1r3.dragoneye.feature.dashboards.component.SharedElements

private val CARD_WIDTH = 160.dp
private val EMPTY_HEIGHT = 360.dp

@Composable
internal fun DashboardGrid(
    state: DashboardListState.Content,
    actions: DashboardListActions,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
    sharedElements: SharedElements? = null,
) {
    RefreshableGrid(
        onRefresh = actions.onRefresh,
        isRefreshing = state.isRefreshing,
        insets = insets,
        modifier = modifier,
    ) {
        state.problem?.let { problem ->
            wideItem(key = "problem") {
                ProblemBanner(error = problem, onRetry = actions.onRefresh, onSignIn = actions.onSignIn)
            }
        }
        if (state.isEmpty) wideItem(key = "empty") { NoDashboards(state.isFiltered) }
        starred(state, actions, sharedElements)
        state.folders.forEach { folder -> folder(folder, actions) }
    }
}

private fun LazyGridScope.starred(
    state: DashboardListState.Content,
    actions: DashboardListActions,
    sharedElements: SharedElements?,
) {
    if (state.starred.isNotEmpty()) {
        wideItem(key = "starred") { SectionHeading(stringResource(R.string.dashboards_starred)) }
        items(state.starred, key = { "starred/${it.uid}" }, contentType = { "card" }) { dashboard ->
            StarredCard(
                dashboard = dashboard,
                onOpen = { actions.onOpen(dashboard.uid) },
                onStar = { actions.onStar(dashboard.uid, it) },
                sharedElements = sharedElements,
                modifier = Modifier.animateItem(),
            )
        }
    }
}

private fun LazyGridScope.folder(
    folder: DashboardFolder,
    actions: DashboardListActions,
) {
    val key = "folder/${folder.name.orEmpty()}"
    wideItem(key = key) { SectionHeading(folder.name ?: stringResource(R.string.dashboards_no_folder)) }
    itemsIndexed(
        items = folder.dashboards,
        key = { _, dashboard -> "$key/${dashboard.uid}" },
        span = { _, _ -> GridItemSpan(maxLineSpan) },
        contentType = { _, _ -> "row" },
    ) { index, dashboard ->
        DashboardRow(
            dashboard = dashboard,
            index = index,
            count = folder.dashboards.size,
            onOpen = { actions.onOpen(dashboard.uid) },
            onStar = { actions.onStar(dashboard.uid, it) },
            modifier = Modifier.animateItem(),
        )
    }
}

/** The dashboards that the phone has, with the age of their data. */
@Composable
internal fun OfflineDashboards(
    state: DashboardListState.Offline,
    actions: DashboardListActions,
    sharedElements: SharedElements?,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
) {
    RefreshableGrid(
        onRefresh = actions.onRefresh,
        isRefreshing = state.isRefreshing,
        insets = insets,
        modifier = modifier,
    ) {
        wideItem(key = "problem") {
            ProblemBanner(
                error = state.error,
                onRetry = actions.onRefresh,
                onSignIn = actions.onSignIn,
                title = state.error.message().title,
            )
        }
        wideItem(key = "offline") { SectionHeading(stringResource(R.string.dashboards_offline)) }
        items(state.dashboards, key = { it.uid }) { dashboard ->
            KeptCard(dashboard, onOpen = { actions.onOpen(dashboard.uid) }, sharedElements = sharedElements)
        }
    }
}

@Composable
private fun RefreshableGrid(
    onRefresh: () -> Unit,
    isRefreshing: Boolean,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
    content: LazyGridScope.() -> Unit,
) {
    val pull = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        state = pull,
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = pull,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
        modifier = modifier.fillMaxSize(),
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(CARD_WIDTH * LocalDensity.current.fontScale.coerceAtLeast(1f)),
            contentPadding =
                PaddingValues(
                    start = 16.dp,
                    top = insets.calculateTopPadding() + 8.dp,
                    end = 16.dp,
                    bottom = insets.calculateBottomPadding() + 16.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxSize(),
            content = content,
        )
    }
}

private fun LazyGridScope.wideItem(
    key: String,
    content: @Composable LazyGridItemScope.() -> Unit,
) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }, contentType = key.substringBefore('/'), content = content)
}

@Composable
private fun NoDashboards(isFiltered: Boolean) {
    EmptyState(
        title = stringResource(if (isFiltered) R.string.dashboards_no_match else R.string.dashboards_empty),
        explanation =
            stringResource(if (isFiltered) R.string.dashboards_no_match_hint else R.string.dashboards_empty_hint),
        modifier = Modifier.height(EMPTY_HEIGHT),
    )
}
