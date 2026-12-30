package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import org.dr460nf1r3.dragoneye.core.ui.layout.StayAtTop
import org.dr460nf1r3.dragoneye.core.ui.layout.belowBar
import org.dr460nf1r3.dragoneye.core.ui.layout.itemMotion
import org.dr460nf1r3.dragoneye.core.ui.layout.readableWidth
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import java.time.ZoneId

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
            contentPadding = PaddingValues(top = MaterialTheme.spacing.headingGap, bottom = bottom),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            modifier = modifier.belowBar(scroll).readableWidth().fillMaxHeight(),
        ) {
            itemsIndexed(queries, key = { _, query -> query.key }) { index, query ->
                QueryRow(
                    query = query,
                    refusal = state.refusal,
                    zone = zone,
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = queries.size),
                    onOpen = { actions.onOpen(query) },
                    onDelete = { actions.onDelete(query) },
                    modifier = Modifier.itemMotion(this),
                )
            }
        }
    }
}
