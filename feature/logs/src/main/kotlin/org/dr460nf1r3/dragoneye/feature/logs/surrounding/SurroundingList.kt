package org.dr460nf1r3.dragoneye.feature.logs.surrounding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import org.dr460nf1r3.dragoneye.core.logs.LogQuery.Direction
import org.dr460nf1r3.dragoneye.core.logs.surrounding.SurroundingLines
import org.dr460nf1r3.dragoneye.core.logview.LogLineRow
import org.dr460nf1r3.dragoneye.core.logview.LogLineSheet
import org.dr460nf1r3.dragoneye.core.logview.rememberOpenLine
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenList
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.feature.logs.R
import org.dr460nf1r3.dragoneye.feature.logs.list.itemOf
import org.dr460nf1r3.dragoneye.feature.logs.list.lines
import java.time.ZoneId

private const val ITEMS_ABOVE_LINES = 1
private const val STATE_SHARE = 0.6f

@Composable
internal fun SurroundingList(
    state: SurroundingState,
    lines: SurroundingLines,
    zone: ZoneId,
    actions: SurroundingActions,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val list = rememberLazyListState()
    val open = rememberOpenLine(remember(lines) { StableList(lines.lines) })
    val time = ShownTime(now = state.openedAt, zone = zone)
    StartAtOpenLine(list = list, lines = lines, visit = state.visit)
    KeepVisibleLines(list, lines)
    ScreenList(insets = insets, modifier = modifier, state = list) {
        item(key = "newer") {
            SurroundingEnd(
                direction = Direction.FORWARD,
                end = state.result.newer,
                lines = lines,
                actions = actions,
                modifier = Modifier.padding(bottom = MaterialTheme.spacing.itemGap),
            )
        }
        if (lines.lines.isEmpty()) {
            item(key = "state") { Box(Modifier.fillParentMaxHeight(STATE_SHARE)) { NoLines() } }
        }
        lines(lines.lines, lines.gaps) { entry ->
            LogLineRow(
                line = entry.line,
                time = time,
                isWrapped = state.isWrapped,
                onClick = { open.show(entry) },
                modifier = Modifier.inSurrounding(isOpenLine = entry.key == lines.openKey),
            )
        }
        item(key = "older") {
            SurroundingEnd(
                direction = Direction.BACKWARD,
                end = state.result.older,
                lines = lines,
                actions = actions,
                modifier = Modifier.padding(top = MaterialTheme.spacing.itemGap),
            )
        }
    }
    open.line?.let { LogLineSheet(line = it, zone = zone, onDismiss = open::close) }
}

@Composable
private fun NoLines() {
    EmptyState(
        title = stringResource(R.string.logs_nothing),
        explanation = stringResource(R.string.logs_surrounding_nothing_hint),
    )
}

// The other rows have the same space at their sides, so all bars are below each other.
@Composable
private fun Modifier.inSurrounding(isOpenLine: Boolean): Modifier {
    val inner = Modifier.padding(horizontal = MaterialTheme.spacing.markGap)
    val name = stringResource(R.string.logs_surrounding_open_line)
    return if (isOpenLine) {
        background(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.shapes.medium)
            .then(inner)
            .semantics { stateDescription = name }
    } else {
        then(inner)
    }
}

// The visit is saved, so a rotation keeps the place of the user, and a new process with other pages does not.
@Composable
private fun StartAtOpenLine(
    list: LazyListState,
    lines: SurroundingLines,
    visit: String,
) {
    var shown by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(visit) {
        if (visit != shown) {
            shown = visit
            list.scrollToMiddle(lines.gaps.itemOf(lines.middle, before = ITEMS_ABOVE_LINES))
        }
    }
}

// The height of the item is known only after it was on the screen. Both steps are in the same frame.
private suspend fun LazyListState.scrollToMiddle(item: Int) {
    scrollToItem(item)
    val height = layoutInfo.visibleItemsInfo.find { it.index == item }?.size ?: return
    val space = layoutInfo.run { viewportEndOffset - viewportStartOffset } - height
    scrollToItem(index = item, scrollOffset = -space / 2)
}

// New lines above the visible ones must not move them. A list with keys keeps its first item in place, but at the top
// this is the button that loads the lines.
@Composable
private fun KeepVisibleLines(
    list: LazyListState,
    lines: SurroundingLines,
) {
    SideEffect(lines.newer) {
        val places = list.layoutInfo.visibleItemsInfo.asSequence()
        places
            .map { item -> item to lines.lines.indexOfFirst { it.key == item.key } }
            .firstOrNull { (_, line) -> line >= 0 }
            ?.let { (item, line) ->
                list.requestScrollToItem(
                    index = lines.gaps.itemOf(line, before = ITEMS_ABOVE_LINES),
                    scrollOffset = -item.offset,
                )
            }
    }
}
