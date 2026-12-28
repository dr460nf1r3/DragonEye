package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.ReducedValue
import org.dr460nf1r3.dragoneye.core.chart.math.GridSize
import org.dr460nf1r3.dragoneye.core.chart.math.gridSize
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList
import kotlin.math.floor

private val SPACE = 8.dp
private val MARK_MARGIN = 6.dp

/**
 * Puts the values of a panel next to each other or above each other. If an item would be smaller than [minimum], the
 * panel scrolls. Ported from packages/grafana-ui/src/components/VizRepeater/VizRepeater.tsx of Grafana 13.4.0
 * (Apache-2.0).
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
        val count = values.size
        val totalWidth = maxWidth
        val grid = gridOf(count = count, orientation = orientation, width = totalWidth, height = maxHeight)
        val cell =
            DpSize(
                width = maxOf(a = density.partOf(totalWidth, grid.columns), b = minimum.width.coerceAtMost(maxWidth)),
                height = maxOf(a = density.partOf(maxHeight, grid.rows), b = minimum.height.coerceAtMost(maxHeight)),
            )
        Column(
            verticalArrangement = Arrangement.spacedBy(SPACE),
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(
                        rememberScrollState(),
                        enabled = cell.width > density.partOf(totalWidth, grid.columns),
                    ),
        ) {
            repeat(grid.rows) { row ->
                val inRow = minOf(a = grid.columns, b = count - row * grid.columns)
                val width = if (row > 0 && row == grid.rows - 1) density.partOf(totalWidth, inRow) else cell.width
                Row(horizontalArrangement = Arrangement.spacedBy(SPACE)) {
                    repeat(inRow) { column ->
                        val value = values[row * grid.columns + column]
                        LinkedValue(value.point, onPoint) {
                            item(value, DpSize(width = maxOf(a = width, b = cell.width), height = cell.height))
                        }
                    }
                }
            }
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
