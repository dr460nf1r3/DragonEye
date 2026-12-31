package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.ReducedValue
import org.dr460nf1r3.dragoneye.core.chart.math.GridSize
import org.dr460nf1r3.dragoneye.core.chart.math.gridSize
import org.dr460nf1r3.dragoneye.core.chart.math.itemsInView
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.ui.layout.InnerList
import org.dr460nf1r3.dragoneye.core.ui.share.PictureNeeds
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import kotlin.math.floor
import androidx.compose.foundation.gestures.Orientation as Direction

private val SPACE = 8.dp
private val MARK_MARGIN = 6.dp

/**
 * Puts the values of a panel next to each other or above each other. If an item would be smaller than [minimum], the
 * panel scrolls, its end fades, and only the items in view are there.
 * Ported from packages/grafana-ui/src/components/VizRepeater/VizRepeater.tsx of Grafana 13.4.0 (Apache-2.0).
 */
@Composable
internal fun ValueGrid(
    values: StableList<ReducedValue>,
    orientation: Orientation,
    minimum: DpSize,
    onPoint: ((DataPoint) -> Unit)?,
    modifier: Modifier = Modifier,
    item: @Composable (value: ReducedValue, size: DpSize) -> Unit,
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier) {
        val grid = gridOf(count = values.size, orientation = orientation, width = maxWidth, height = maxHeight)
        PictureNeeds {
            DpSize(
                width = (minimum.width + SPACE) * grid.columns - SPACE - maxWidth,
                height = (minimum.height + SPACE) * grid.rows - SPACE - maxHeight,
            )
        }
        val shared =
            DpSize(width = density.partOf(maxWidth, grid.columns), height = density.partOf(maxHeight, grid.rows))
        val cell =
            DpSize(
                width = maxOf(a = shared.width, b = minimum.width.coerceAtMost(maxWidth)),
                height = maxOf(a = shared.height, b = minimum.height.coerceAtMost(maxHeight)),
            )
        val linked: @Composable (ReducedValue, DpSize) -> Unit = { value, size ->
            LinkedValue(value.point, onPoint) { item(value, size) }
        }
        if (grid.rows == 1) {
            SingleRow(values = values, cell = cell, item = linked)
        } else {
            val columns = grid.columns
            Rows(values = values, columns = columns, cell = cell, isWide = cell.width > shared.width, item = linked)
        }
    }
}

@Composable
private fun LinkedValue(
    point: DataPoint?,
    onPoint: ((DataPoint) -> Unit)?,
    content: @Composable () -> Unit,
) {
    val isLinked = point != null && onPoint != null
    val linked =
        if (point != null &&
            onPoint != null
        ) {
            Modifier.clip(MaterialTheme.shapes.large).opens(point, onPoint)
        } else {
            Modifier
        }
    Box(linked) {
        content()
        if (isLinked) LinkMark(Modifier.align(Alignment.TopEnd).padding(MARK_MARGIN))
    }
}

@Composable
private fun SingleRow(
    values: StableList<ReducedValue>,
    cell: DpSize,
    item: @Composable (value: ReducedValue, size: DpSize) -> Unit,
) {
    val scroll = rememberLazyListState()
    LazyRow(
        state = scroll,
        horizontalArrangement = Arrangement.spacedBy(SPACE),
        modifier = Modifier.endFade(scroll, Direction.Horizontal),
    ) { items(values.size) { item(values[it], cell) } }
}

@Composable
private fun BoxWithConstraintsScope.Rows(
    values: StableList<ReducedValue>,
    columns: Int,
    cell: DpSize,
    isWide: Boolean,
    item: @Composable (value: ReducedValue, size: DpSize) -> Unit,
) {
    val density = LocalDensity.current
    val scroll = rememberScrollState()
    val list = rememberLazyListState()
    val rows = Math.ceilDiv(values.size, columns)
    InnerList(
        state = list,
        verticalArrangement = Arrangement.spacedBy(SPACE),
        modifier =
            Modifier
                .endFade(list, Direction.Vertical)
                .endFade(scroll, Direction.Horizontal)
                .horizontalScroll(scroll, enabled = isWide),
    ) {
        items(rows) { row ->
            val first = row * columns
            val count = minOf(a = columns, b = values.size - first)
            val width = if (row == rows - 1) density.partOf(maxWidth, count) else cell.width
            val size = cell.copy(width = maxOf(a = width, b = cell.width))
            ItemsInView(count = count, width = size.width, scroll = scroll) { item(values[first + it], size) }
        }
    }
}

// A row can have a hundred items.
@Composable
private fun ItemsInView(
    count: Int,
    width: Dp,
    scroll: ScrollState,
    item: @Composable (Int) -> Unit,
) {
    val step = with(LocalDensity.current) { width.roundToPx() + SPACE.roundToPx() }
    val visible by remember(key1 = count, key2 = step, key3 = scroll) {
        derivedStateOf { itemsInView(from = scroll.value, length = scroll.viewportSize, step = step, count = count) }
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(SPACE),
        modifier =
            Modifier
                .width((width + SPACE) * count - SPACE)
                .offset { IntOffset(x = visible.first * step, y = 0) },
    ) {
        visible.forEach { item(it) }
    }
}

// A part of a pixel in each item would make the row longer than the panel.
private fun Density.partOf(
    length: Dp,
    count: Int,
): Dp = floor(((length - SPACE * (count - 1)) / count).toPx()).toDp()

private fun gridOf(
    count: Int,
    orientation: Orientation,
    width: Dp,
    height: Dp,
): GridSize =
    when (orientation) {
        Orientation.AUTO -> gridSize(width = width.value.toDouble(), height = height.value.toDouble(), count = count)
        Orientation.HORIZONTAL -> GridSize(columns = 1, rows = count)
        Orientation.VERTICAL -> GridSize(columns = count, rows = 1)
    }
