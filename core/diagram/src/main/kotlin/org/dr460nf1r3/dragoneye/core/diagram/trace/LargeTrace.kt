package org.dr460nf1r3.dragoneye.core.diagram.trace

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.diagram.R
import org.dr460nf1r3.dragoneye.core.ui.layout.SearchField
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private val BUTTON_SIZE = 48.dp

/** A trace on a whole screen. The user can search it, hide a part of it, and see the details of a span. */
@Composable
internal fun LargeTrace(
    scene: TraceScene,
    modifier: Modifier = Modifier,
) {
    val search = rememberTextFieldState()
    var closed by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val rows = rememberRows(scene.trace, StableList(closed), search.text.toString())
    Column(
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap),
        modifier = modifier.fillMaxSize(),
    ) {
        SearchField(search, stringResource(R.string.diagram_search_spans))
        if (rows.isEmpty()) {
            PanelMessage(stringResource(R.string.diagram_no_span))
        } else {
            LazyColumn {
                items(rows, key = { it.span.id }) { row ->
                    val id = row.span.id
                    SpanLine(
                        scene = scene,
                        row = row,
                        isClosed = id in closed,
                        onToggle = { closed = if (id in closed) closed - id else closed + id },
                        modifier = Modifier.clickable { selected = id },
                    )
                }
            }
        }
    }
    scene.trace.rows.find { it.span.id == selected }?.let { row ->
        SpanSheet(scene = scene, span = row.span, onDismiss = { selected = null })
    }
}

@Composable
private fun SpanLine(
    scene: TraceScene,
    row: TraceRow,
    isClosed: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = MaterialTheme.spacing
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(start = spacing.itemGap * row.depth.coerceAtMost(MOST_STEPS)),
    ) {
        Box(Modifier.size(BUTTON_SIZE)) {
            if (row.childCount > 0) {
                val label = if (isClosed) R.string.diagram_show_children else R.string.diagram_hide_children
                IconButton(onClick = onToggle) {
                    Icon(
                        painter =
                            painterResource(if (isClosed) Icons.drawable.ui_expand else Icons.drawable.ui_collapse),
                        contentDescription = stringResource(label, row.span.operation),
                    )
                }
            }
        }
        SpanItem(scene = scene, row = row, modifier = Modifier.weight(1f).padding(vertical = spacing.itemGap))
    }
}

// The last rows stay while the next ones are not ready.
@Composable
private fun rememberRows(
    trace: Trace,
    closed: StableList<String>,
    search: String,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
): List<TraceRow> {
    val rows by produceState(initialValue = trace.rows, key1 = trace, key2 = closed, key3 = search) {
        value = withContext(dispatcher) { trace.shown(closed.toSet(), search) }
    }
    return rows
}
