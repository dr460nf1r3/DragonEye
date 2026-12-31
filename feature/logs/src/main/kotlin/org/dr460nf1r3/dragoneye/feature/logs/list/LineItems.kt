package org.dr460nf1r3.dragoneye.feature.logs.list

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.logs.LogGap
import org.dr460nf1r3.dragoneye.core.logs.line.KeyedLine
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * The [lines] with a notice at each of the [gaps]. The list has up to 10,000 lines, so it is cut at the few gaps and
 * not searched for each row.
 */
internal fun LazyListScope.lines(
    lines: List<KeyedLine>,
    gaps: List<LogGap>,
    row: @Composable (KeyedLine) -> Unit,
) {
    var start = 0
    gaps.forEachIndexed { index, gap ->
        items(
            lines.subList(fromIndex = start, toIndex = gap.above),
            key = { it.key },
            contentType = { KeyedLine::class },
        ) { row(it) }
        item(key = "gap ${gaps.size - index}") {
            GapNotice(gap.reason, Modifier.padding(vertical = MaterialTheme.spacing.itemGap))
        }
        start = gap.above
    }
    items(lines.drop(start), key = { it.key }, contentType = { KeyedLine::class }) { row(it) }
}

/** The item of the line at the [index], behind the [before] items above the lines. */
internal fun List<LogGap>.itemOf(
    index: Int,
    before: Int,
): Int = before + index + count { it.above <= index }
