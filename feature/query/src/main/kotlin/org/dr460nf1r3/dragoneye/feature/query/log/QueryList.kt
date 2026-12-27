package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import java.time.ZoneId

private val READABLE_WIDTH = 720.dp

@Composable
internal fun QueryList(
    state: QueryLogState.Content,
    list: ShownList,
    zone: ZoneId,
    scroll: LazyListState,
    bottom: Dp,
    actions: QueryLogActions,
    modifier: Modifier = Modifier,
) {
    val queries = state.queries(list)
    if (queries.isEmpty()) {
        EmptyState(
            title = stringResource(list.empty),
            explanation = stringResource(list.emptyHint),
            modifier = modifier,
        )
    } else {
        StayAtTop(scroll, queries.first().key)
        LazyColumn(
            state = scroll,
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = bottom + 16.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            modifier = modifier.widthIn(max = READABLE_WIDTH).fillMaxHeight(),
        ) {
            itemsIndexed(queries, key = { _, query -> query.key }) { index, query ->
                QueryRow(
                    query = query,
                    zone = zone,
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = queries.size),
                    onOpen = { actions.onOpen(query.query) },
                    onDelete = { actions.onDelete(query) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

// The list keeps its place when a row comes in above it. The first row that comes back would thus not be visible.
@Composable
private fun StayAtTop(
    scroll: LazyListState,
    firstKey: String,
) {
    SideEffect(firstKey) {
        if (scroll.firstVisibleItemIndex == 0 && scroll.firstVisibleItemScrollOffset == 0) {
            scroll.requestScrollToItem(0)
        }
    }
}
