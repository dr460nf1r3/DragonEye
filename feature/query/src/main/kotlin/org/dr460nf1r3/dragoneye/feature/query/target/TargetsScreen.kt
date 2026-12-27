package org.dr460nf1r3.dragoneye.feature.query.target

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget.Health
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.query.R
import org.dr460nf1r3.dragoneye.feature.query.target.listing.CountChip
import org.dr460nf1r3.dragoneye.feature.query.target.listing.FilterBar
import org.dr460nf1r3.dragoneye.feature.query.target.listing.GroupTitle
import org.dr460nf1r3.dragoneye.feature.query.target.listing.ListTime
import org.dr460nf1r3.dragoneye.feature.query.target.listing.Listing
import org.dr460nf1r3.dragoneye.feature.query.target.listing.ListingColumn
import org.dr460nf1r3.dragoneye.feature.query.target.listing.ListingScaffold
import org.dr460nf1r3.dragoneye.feature.query.target.listing.NoMatch
import java.time.ZoneId
import java.time.ZoneOffset

private val SHOWN_FIRST = listOf(Health.DOWN, Health.UP, Health.UNKNOWN)

@Composable
internal fun TargetsScreen(
    state: Listing<TargetOverview>,
    zone: ZoneId,
    actions: TargetActions,
    modifier: Modifier = Modifier,
) {
    ListingScaffold(
        title = R.string.targets_title,
        listing = state,
        actions = actions.list,
        modifier = modifier,
    ) { loaded, insets ->
        if (loaded.content.poolNames.isEmpty()) {
            NoTargets(loaded = loaded, zone = zone, actions = actions, insets = insets)
        } else {
            TargetList(loaded = loaded, zone = zone, actions = actions, insets = insets)
        }
    }
}

@Composable
private fun NoTargets(
    loaded: Listing.Loaded<TargetOverview>,
    zone: ZoneId,
    actions: TargetActions,
    insets: PaddingValues,
) {
    TargetColumn(
        loaded = loaded,
        time = ListTime(loaded.loadedAt, zone),
        actions = actions,
        insets = insets,
        rows = {
            item(key = "empty") {
                EmptyState(
                    title = stringResource(R.string.targets_empty),
                    explanation = stringResource(R.string.targets_empty_hint),
                    modifier = Modifier.fillParentMaxHeight(),
                )
            }
        },
    )
}

@Composable
private fun TargetList(
    loaded: Listing.Loaded<TargetOverview>,
    zone: ZoneId,
    actions: TargetActions,
    insets: PaddingValues,
) {
    val overview = loaded.content
    val time = ListTime(loaded.loadedAt, zone)
    val text = rememberTextFieldState(overview.filter.search)
    TargetColumn(
        loaded = loaded,
        time = time,
        actions = actions,
        insets = insets,
        rows = {
            if (overview.pools.isEmpty()) {
                item(key = "no match") {
                    NoMatch(
                        title = R.string.targets_no_match,
                        explanation = R.string.targets_no_match_hint,
                        onClear = {
                            text.clearText()
                            actions.list.onClearFilter()
                        },
                    )
                }
            }
            overview.pools.forEach { pool -> pool(pool, time) }
        },
        content = { TargetFilterBar(overview, text, actions) },
    )
}

@Composable
private fun TargetFilterBar(
    overview: TargetOverview,
    text: TextFieldState,
    actions: TargetActions,
) {
    FilterBar(text = text, hint = R.string.targets_search, onSearch = actions.list.onSearch) {
        SHOWN_FIRST.forEach { health ->
            CountChip(
                state = health.label,
                count = overview.counts[health] ?: 0,
                mark = health.mark,
                isChosen = health in overview.filter.health,
                onToggle = { actions.onToggle(health) },
            )
        }
        PoolMenu(overview = overview, onToggle = actions.onTogglePool)
    }
}

@Composable
private fun TargetColumn(
    loaded: Listing.Loaded<TargetOverview>,
    time: ListTime,
    actions: TargetActions,
    insets: PaddingValues,
    rows: LazyListScope.() -> Unit,
    content: @Composable () -> Unit = {},
) {
    ListingColumn(
        loaded = loaded,
        time = time,
        actions = actions.list,
        insets = insets,
        modifier =
            Modifier
                .windowInsetsPadding(ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal))
                .padding(top = insets.calculateTopPadding()),
        rows = rows,
        content = content,
    )
}

private fun LazyListScope.pool(
    pool: TargetOverview.Pool,
    time: ListTime,
) {
    item(key = "pool/${pool.name}", contentType = "pool") {
        GroupTitle(
            name = pool.name,
            detail = stringResource(R.string.targets_pool_up, pool.up, pool.total),
            modifier = Modifier.animateItem(),
        )
    }
    itemsIndexed(pool.items, key = { _, item -> item.id }, contentType = { _, _ -> "target" }) { index, item ->
        var isExpanded by rememberSaveable { mutableStateOf(false) }
        TargetRow(
            target = item.target,
            time = time,
            shapes = ListItemDefaults.segmentedShapes(index = index, count = pool.items.size),
            isExpanded = isExpanded,
            onToggle = { isExpanded = !isExpanded },
            modifier = Modifier.animateItem(),
        )
    }
}

@PreviewLightDark
@Composable
private fun TargetsScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        TargetsScreen(Listing.Failed(StackError.Unreachable), zone = ZoneOffset.UTC, actions = TargetActions())
    }
}
