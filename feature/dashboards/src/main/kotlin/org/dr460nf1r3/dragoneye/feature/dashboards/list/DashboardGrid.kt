package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.layout.RefreshBox
import org.dr460nf1r3.dragoneye.core.ui.layout.SectionHeading
import org.dr460nf1r3.dragoneye.core.ui.layout.gapAbove
import org.dr460nf1r3.dragoneye.core.ui.layout.headingItem
import org.dr460nf1r3.dragoneye.core.ui.layout.itemMotion
import org.dr460nf1r3.dragoneye.core.ui.layout.screenPadding
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.Notice
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.dashboards.R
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
    notice: Notice? = null,
) {
    val hasCard = state.problem != null || notice != null
    RefreshableGrid(
        onRefresh = actions.onRefresh,
        isRefreshing = state.isRefreshing,
        insets = insets,
        modifier = modifier,
    ) {
        notice?.let { notice(it) }
        state.problem?.let { problem -> problem(problem, actions, isFirst = notice == null) }
        if (state.isEmpty) wideItem(key = "empty") { NoDashboards(state.isFiltered) }
        starred(state = state, actions = actions, isFirst = !hasCard, sharedElements = sharedElements)
        state.folders.forEachIndexed { index, folder ->
            val isFirst = index == 0 && state.starred.isEmpty() && !hasCard
            folder(folder = folder, actions = actions, isFirst = isFirst, sharedElements = sharedElements)
        }
    }
}

private fun LazyGridScope.notice(notice: Notice) {
    wideItem(key = "notice") { Box(Modifier.itemMotion(this)) { notice.card() } }
}

private fun LazyGridScope.problem(
    error: StackError,
    actions: DashboardListActions,
    isFirst: Boolean,
) {
    wideItem(key = "problem") {
        ErrorCard(
            error = error,
            onRetry = actions.onRefresh,
            onSignIn = actions.onSignIn,
            modifier = Modifier.padding(top = if (isFirst) 0.dp else MaterialTheme.spacing.cardGap),
        )
    }
}

private fun LazyGridScope.starred(
    state: DashboardListState.Content,
    actions: DashboardListActions,
    isFirst: Boolean,
    sharedElements: SharedElements?,
) {
    if (state.starred.isNotEmpty()) {
        wideItem(key = "starred") {
            CardsHeading(stringResource(R.string.dashboards_starred), isFirst = isFirst)
        }
        items(state.starred, key = { "starred/${it.uid}" }, contentType = { "card" }) { dashboard ->
            StarredCard(
                dashboard = dashboard,
                onOpen = { actions.onOpen(dashboard.uid, false) },
                onStar = { actions.onStar(dashboard.uid, it) },
                sharedElements = sharedElements,
                modifier = Modifier.itemMotion(this),
            )
        }
    }
}

private fun LazyGridScope.folder(
    folder: DashboardFolder,
    actions: DashboardListActions,
    isFirst: Boolean,
    sharedElements: SharedElements?,
) {
    val key = "folder/${folder.name.orEmpty()}"
    wideItem(key = key) {
        SectionHeading(folder.name ?: stringResource(R.string.dashboards_no_folder), Modifier.headingItem(isFirst))
    }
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
            onOpen = { actions.onOpen(dashboard.uid, true) },
            onStar = { actions.onStar(dashboard.uid, it) },
            sharedElements = sharedElements,
            modifier = Modifier.itemMotion(this).gapAbove(index, ListItemDefaults.SegmentedGap),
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
    notice: Notice? = null,
) {
    RefreshableGrid(
        onRefresh = actions.onRefresh,
        isRefreshing = state.isRefreshing,
        insets = insets,
        modifier = modifier,
    ) {
        notice?.let { notice(it) }
        problem(state.error, actions, isFirst = notice == null)
        wideItem(key = "offline") { CardsHeading(stringResource(R.string.dashboards_offline), isFirst = false) }
        items(state.dashboards, key = { it.uid }) { dashboard ->
            KeptCard(dashboard, onOpen = { actions.onOpen(dashboard.uid, false) }, sharedElements = sharedElements)
        }
    }
}

// A card brings the gap above it, because the grid decides how many of them are in a row.
@Composable
private fun CardsHeading(
    text: String,
    isFirst: Boolean,
) {
    SectionHeading(text, Modifier.padding(top = if (isFirst) 0.dp else MaterialTheme.spacing.sectionGap))
}

@Composable
private fun RefreshableGrid(
    onRefresh: () -> Unit,
    isRefreshing: Boolean,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
    content: LazyGridScope.() -> Unit,
) {
    val spacing = MaterialTheme.spacing
    RefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, insets = insets, modifier = modifier) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(CARD_WIDTH * LocalDensity.current.fontScale.coerceAtLeast(1f)),
            contentPadding = screenPadding(insets),
            horizontalArrangement = Arrangement.spacedBy(spacing.cardGap),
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
