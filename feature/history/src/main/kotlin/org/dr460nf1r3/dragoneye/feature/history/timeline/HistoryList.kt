package org.dr460nf1r3.dragoneye.feature.history.timeline

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.feature.history.R
import org.dr460nf1r3.dragoneye.feature.history.filter.LabelFilter
import org.dr460nf1r3.dragoneye.feature.history.filter.PeriodButtons
import java.time.ZoneId

private const val STATE_SHARE = 0.7f
private val READABLE_WIDTH = 720.dp

/** The entry that the user chose, in the history of all alerts or of one. */
internal data class Selection(
    val id: Long?,
    val isOneAlert: Boolean,
    val onSelect: (Long) -> Unit,
)

/** The filter scrolls away with the entries, because with a large font it needs half of a phone. */
@Composable
internal fun HistoryList(
    state: HistoryState.Open,
    zone: ZoneId,
    selection: Selection,
    actions: HistoryActions,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val pull = rememberPullToRefreshState()
    val isRefreshing = (state.timeline as? Timeline.Content)?.isRefreshing == true
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = actions.onRefresh,
        state = pull,
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = pull,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize(),
    ) {
        val content = state.timeline as? Timeline.Content
        val days = remember(content?.entries, zone) { content?.entries.orEmpty().byDay(zone) }
        val text = content?.let { entryText(zone, it.loadedAt) }
        LazyColumn(
            contentPadding =
                PaddingValues(start = 16.dp, end = 16.dp, bottom = insets.calculateBottomPadding() + 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.widthIn(max = READABLE_WIDTH).fillMaxSize(),
        ) {
            item(key = "filter") {
                Filters(state = state, zone = zone, isOneAlert = selection.isOneAlert, actions = actions)
            }
            stateItem(state.timeline, actions)
            if (text != null) days.forEach { day -> day(day, text, selection) }
            if (content != null) footer(content, actions)
        }
    }
}

@Composable
private fun Filters(
    state: HistoryState.Open,
    zone: ZoneId,
    isOneAlert: Boolean,
    actions: HistoryActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
        PeriodButtons(period = state.filter.period, zone = zone, onShow = actions.onShow)
        if (!isOneAlert) {
            LabelFilter(filter = state.filter, onAdd = actions.onAdd, onRemove = actions.onRemove)
        }
    }
}

// What is there in place of the entries, or above them.
private fun LazyListScope.stateItem(
    timeline: Timeline,
    actions: HistoryActions,
) {
    when (timeline) {
        Timeline.Loading -> {
            item(key = "loading") { LoadingState(Modifier.fillParentMaxHeight(STATE_SHARE)) }
        }

        is Timeline.Failed -> {
            item(key = "failed") {
                ErrorState(
                    error = timeline.error.fromRelay(),
                    onRetry = actions.onRefresh,
                    onSignIn = actions.onSignIn,
                    modifier = Modifier.fillParentMaxHeight(STATE_SHARE),
                )
            }
        }

        is Timeline.Content -> {
            timeline.problem?.let { problem ->
                item(key = "problem") {
                    HistoryProblem(problem.fromRelay(), onRetry = actions.onRefresh, onSignIn = actions.onSignIn)
                }
            }
            if (timeline.entries.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        title = stringResource(R.string.history_empty),
                        explanation = stringResource(R.string.history_empty_hint),
                        modifier = Modifier.fillParentMaxHeight(STATE_SHARE),
                    )
                }
            }
        }
    }
}

// The relay refuses its token and not the account of the user, so the usual text does not help.
@Composable
@ReadOnlyComposable
private fun StackError.fromRelay(): StackError =
    if (this == StackError.Forbidden(reason = null)) {
        StackError.Forbidden(stringResource(R.string.history_relay_refused))
    } else {
        this
    }

private fun LazyListScope.day(
    day: HistoryDay,
    text: EntryText,
    selection: Selection,
) {
    stickyHeader(key = day.date.toString(), contentType = "day") { DayHeading(text.day(day.date)) }
    itemsIndexed(
        items = day.entries,
        key = { _, entry -> entry.occurrence.id },
        contentType = { _, _ -> "entry" },
    ) { index, entry ->
        EntryRow(
            entry = entry,
            text = text,
            shapes = ListItemDefaults.segmentedShapes(index = index, count = day.entries.size),
            isSelected = entry.occurrence.id == selection.id,
            isOneAlert = selection.isOneAlert,
            onSelect = { selection.onSelect(entry.occurrence.id) },
            modifier = Modifier.animateItem(),
        )
    }
}

@Composable
private fun DayHeading(text: String) {
    Surface(Modifier.fillMaxWidth()) {
        SectionHeading(text, Modifier.padding(start = 4.dp, top = 12.dp, bottom = 8.dp))
    }
}

// The end of the list is on the screen, so the user wants to see what is before it.
private fun LazyListScope.footer(
    content: Timeline.Content,
    actions: HistoryActions,
) {
    val next = content.next ?: return
    item(key = "more") {
        SideEffect(next, content.isReadyForMore) { if (content.isReadyForMore) actions.onLoadMore(next) }
        val problem = content.moreProblem
        if (problem == null) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                LoadingIndicator()
            }
        } else {
            HistoryProblem(
                error = problem.fromRelay(),
                onRetry = { actions.onLoadMore(next) },
                onSignIn = actions.onSignIn,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}
