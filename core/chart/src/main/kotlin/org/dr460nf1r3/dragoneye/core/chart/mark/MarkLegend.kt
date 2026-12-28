package org.dr460nf1r3.dragoneye.core.chart.mark

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.chart.panel.CompactLegend
import org.dr460nf1r3.dragoneye.core.chart.panel.LegendItem
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList

/** The [names] next to each other with a block in their colour. At most [limit] of them are visible. */
@Composable
public fun MarkLegend(
    names: StableList<MarkName>,
    limit: Int,
    modifier: Modifier = Modifier,
) {
    CompactLegend(
        items = StableList(names.map { LegendItem(name = it.name, color = it.color.reason, isFilled = true) }),
        limit = limit,
        modifier = modifier,
    )
}
