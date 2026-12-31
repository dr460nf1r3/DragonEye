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
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.layout.HeadingAction
import org.dr460nf1r3.dragoneye.core.ui.layout.RefreshBox
import org.dr460nf1r3.dragoneye.core.ui.layout.SectionHeading
import org.dr460nf1r3.dragoneye.core.ui.layout.belowBar
import org.dr460nf1r3.dragoneye.core.ui.layout.gapAbove
import org.dr460nf1r3.dragoneye.core.ui.layout.headingItem
import org.dr460nf1r3.dragoneye.core.ui.layout.itemMotion
import org.dr460nf1r3.dragoneye.core.ui.layout.screenPadding
import org.dr460nf1r3.dragoneye.core.ui.navigation.SharedElements
import org.dr460nf1r3.dragoneye.core.ui.state.Emptiness
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyListState
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.KeptNotice
import org.dr460nf1r3.dragoneye.core.ui.state.Notice
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.RefusedStarNotice
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardOrigin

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
        notices(state, actions, notice)
        if (state.isEmpty) wideItem(key = "empty") { NoDashboards(state) }
        starred(state = state, actions = actions, isFirst = !hasCard, sharedElements = sharedElements)
        recent(
            state = state,
            actions = actions,
            isFirst = !hasCard && state.starred.isEmpty(),
            sharedElements = sharedElements,
        )
        state.folders.forEachIndexed { index, folder ->
            val isFirst = index == 0 && state.starred.isEmpty() && state.recent.isEmpty() && !hasCard
            folder(
                folder = folder,
                state = state,
                actions = actions,
                isFirst = isFirst,
                sharedElements = sharedElements,
            )
        }
    }
}

private fun LazyGridScope.notices(
    state: DashboardListState.Content,
    actions: DashboardListActions,
    notice: Notice?,
) {
    notice?.let {
        wideItem(key = "notice") { Box(Modifier.itemMotion(this).gapBelow(state.hasNotice)) { it.card() } }
    }
    state.refusedStar?.let { refused ->
        wideItem(key = "star") {
            RefusedStarNotice(
                refused = refused,
                onRetry = { actions.onStar(refused.uid, refused.isStarred) },
                onSignIn = actions.onSignIn,
                modifier = Modifier.itemMotion(this).gapBelow(state.problem != null),
            )
        }
    }
    state.problem?.let { problem ->
        wideItem(key = "problem") {
            KeptNotice(
                error = problem,
                readAt = state.time.readAt,
                onRetry = actions.onRefresh,
                onSignIn = actions.onSignIn,
                modifier = Modifier.itemMotion(this),
            )
        }
    }
}

@Composable
@ReadOnlyComposable
private fun Modifier.gapBelow(isNeeded: Boolean) =
    if (isNeeded) padding(bottom = MaterialTheme.spacing.cardGap) else this

private fun LazyGridScope.starred(
    state: DashboardListState.Content,
    actions: DashboardListActions,
    isFirst: Boolean,
    sharedElements: SharedElements?,
) {
    if (state.starred.isNotEmpty()) {
        wideItem(key = "starred") {
            SectionHeading(stringResource(R.string.dashboards_starred), Modifier.cardsHeading(isFirst))
        }
        items(state.starred, key = { "starred/${it.uid}" }, contentType = { "card" }) { dashboard ->
            StarredCard(
                dashboard = dashboard,
                savedState = state.savedStateOf(dashboard.uid),
                onOpen = { actions.onOpen(dashboard.uid, DashboardOrigin.STARRED) },
                onStar = { actions.onStar(dashboard.uid, it) },
                sharedElements = sharedElements,
                modifier = Modifier.itemMotion(this),
            )
        }
    }
}

private fun LazyGridScope.recent(
    state: DashboardListState.Content,
    actions: DashboardListActions,
    isFirst: Boolean,
    sharedElements: SharedElements?,
) {
    if (state.recent.isNotEmpty()) {
        wideItem(key = "recent") {
            SectionHeading(
                text = stringResource(R.string.dashboards_recent),
                action =
                    HeadingAction(
                        text = stringResource(R.string.dashboards_recent_clear),
                        description = stringResource(R.string.dashboards_recent_clear_all),
                        onClick = actions.onClearRecent,
                    ),
                modifier = Modifier.cardsHeading(isFirst),
            )
        }
        items(state.recent, key = { "recent/${it.dashboard.uid}" }, contentType = { "recentCard" }) { recent ->
            RecentCard(
                recent = recent,
                onOpen = { actions.onOpen(recent.dashboard.uid, DashboardOrigin.RECENT) },
                sharedElements = sharedElements,
                modifier = Modifier.itemMotion(this),
            )
        }
    }
}

private fun LazyGridScope.folder(
    folder: DashboardFolder,
    state: DashboardListState.Content,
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
            savedState = state.savedStateOf(dashboard.uid),
            index = index,
            count = folder.dashboards.size,
            onOpen = { actions.onOpen(dashboard.uid, DashboardOrigin.FOLDER) },
            onStar = { actions.onStar(dashboard.uid, it) },
            sharedElements = sharedElements,
            modifier = Modifier.itemMotion(this).gapAbove(index, ListItemDefaults.SegmentedGap),
        )
    }
}

// A card brings the gap above it, because the grid decides how many of them are in a row.
@Composable
@ReadOnlyComposable
private fun Modifier.cardsHeading(isFirst: Boolean): Modifier =
    padding(top = if (isFirst) 0.dp else MaterialTheme.spacing.sectionGap)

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
        val grid = rememberLazyGridState()
        LazyVerticalGrid(
            state = grid,
            columns = GridCells.Adaptive(CARD_WIDTH * LocalDensity.current.fontScale.coerceAtLeast(1f)),
            contentPadding = screenPadding(insets),
            horizontalArrangement = Arrangement.spacedBy(spacing.cardGap),
            modifier = Modifier.belowBar(grid).fillMaxSize(),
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
private fun NoDashboards(state: DashboardListState.Content) {
    val modifier = Modifier.height(EMPTY_HEIGHT)
    if (state.isFiltered) {
        EmptyState(
            title = stringResource(R.string.dashboards_no_match),
            explanation = stringResource(R.string.dashboards_no_match_hint),
            modifier = modifier,
        )
    } else {
        EmptyListState(Emptiness.DASHBOARDS, state.time, modifier)
    }
}
