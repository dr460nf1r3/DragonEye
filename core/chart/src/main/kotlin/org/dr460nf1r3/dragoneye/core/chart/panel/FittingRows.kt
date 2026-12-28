package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.constrainHeight
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private const val MORE = "more"

/**
 * As many whole rows of a card as have space. If some have none, the last line is [more], with the number of the rows
 * that are [shown][row]. The line is also there if no row has space, because an empty card says nothing. The number of
 * rows that fit can be too many for the content, so [lastOf] can make it smaller.
 */
@Composable
public fun FittingRows(
    count: Int,
    more: @Composable (shown: Int) -> Unit,
    modifier: Modifier = Modifier,
    lastOf: (Int) -> Int = { it },
    row: @Composable (index: Int) -> Unit,
) {
    val reserved = MaterialTheme.run { typography.labelMedium.lineHeight to spacing.lineGap }
    SubcomposeLayout(modifier) { constraints ->
        val limits = constraints.copy(minWidth = 0, minHeight = 0)
        val rows = mutableListOf<Placeable>()
        var height = 0
        while (rows.size < count && height <= constraints.maxHeight) {
            val index = rows.size
            subcompose(index) { row(index) }.forEach { rows += it.measure(limits) }
            height = rows.sumOf { it.height }
        }
        var visible: List<Placeable> = rows
        if (height > constraints.maxHeight) {
            val space = constraints.maxHeight - reserved.run { first.roundToPx() + second.roundToPx() }
            val ends = rows.runningFold(0) { end, item -> end + item.height }.drop(1)
            val shown = lastOf(ends.count { it <= space })
            visible = rows.take(shown) + subcompose(MORE) { more(shown) }.map { it.measure(limits) }
        }
        layout(width = constraints.maxWidth, height = constraints.constrainHeight(visible.sumOf { it.height })) {
            var top = 0
            visible.forEach { item ->
                item.placeRelative(x = 0, y = top)
                top += item.height
            }
        }
    }
}
