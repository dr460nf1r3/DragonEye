package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.dashboard.logs.logLines
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.line.KeyedLine
import org.dr460nf1r3.dragoneye.core.logs.line.withKeys
import org.dr460nf1r3.dragoneye.core.logview.LogLineRow
import org.dr460nf1r3.dragoneye.core.logview.LogLineSheet
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import java.time.Instant
import java.time.ZoneId

/** The lines scroll in the panel. It starts at the newest line, which is at the bottom if the oldest one is first. */
@Composable
internal fun LogsPanel(
    data: PanelData,
    content: PanelContent.Logs,
    range: TimeRange?,
    zone: ZoneId,
    hasDetails: Boolean,
    modifier: Modifier = Modifier,
) {
    Calculated(
        SameObject(data),
        calculate = { StableList(data.logLines().withKeys()) },
        modifier = modifier,
    ) { lines ->
        LogsPanel(
            lines = lines,
            content = content,
            range = range,
            zone = zone,
            hasDetails = hasDetails,
        )
    }
}

@Composable
private fun LogsPanel(
    lines: StableList<KeyedLine>,
    content: PanelContent.Logs,
    range: TimeRange?,
    zone: ZoneId,
    hasDetails: Boolean,
    modifier: Modifier = Modifier,
) {
    val time = ShownTime(now = range?.end ?: lines.firstOrNull()?.run { line.time } ?: Instant.EPOCH, zone = zone)
    var openKey by rememberSaveable { mutableStateOf<String?>(null) }
    val open = rememberOpenLine(openKey, lines)
    if (lines.isEmpty()) {
        PanelMessage(stringResource(R.string.chart_no_lines), modifier)
    } else {
        LineList(
            lines = lines,
            content = content,
            time = time,
            onOpen = { line: KeyedLine -> openKey = line.key }.takeIf { hasDetails && content.hasDetails },
            modifier = modifier,
        )
    }
    if (open != null) LogLineSheet(line = open, time = time, onDismiss = { openKey = null })
}

// The next refresh can come without the line that the user reads.
@Composable
private fun rememberOpenLine(
    key: String?,
    lines: StableList<KeyedLine>,
): LogLine? = remember(key) { lines.find { it.key == key }?.line }

@Composable
private fun LineList(
    lines: StableList<KeyedLine>,
    content: PanelContent.Logs,
    time: ShownTime,
    onOpen: ((KeyedLine) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val state = rememberLazyListState()
    FollowNewest(state, lines)
    LazyColumn(
        state = state,
        reverseLayout = !content.isNewestFirst,
        verticalArrangement = Arrangement.Top,
        modifier = modifier,
    ) {
        items(lines, key = { it.key }) { item ->
            LogLineRow(
                line = item.line,
                time = time.takeIf { content.hasTime },
                isWrapped = content.isWrapped,
                onClick = onOpen?.let { { it(item) } },
                isLevelShown = content.hasLevel,
            )
        }
    }
}

// A list with keys keeps the line that it shows, so the new lines of a refresh would be out of sight.
@Composable
private fun FollowNewest(
    state: LazyListState,
    lines: StableList<KeyedLine>,
) {
    DisposableEffect(lines) {
        if (state.firstVisibleItemIndex == 0 && state.firstVisibleItemScrollOffset == 0) state.requestScrollToItem(0)
        onDispose {}
    }
}
