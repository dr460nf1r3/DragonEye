package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineModel
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions

/** The rows of one page with their [legend], which is empty if the dashboard does not want one. */
@Immutable
internal data class TimelinePage(
    val model: TimelineModel,
    val legend: StableList<LegendItem>,
    val count: Int,
)

internal fun TimelineModel.firstPage(
    rowsPerPage: Int?,
    legend: LegendOptions,
    region: Region,
): TimelinePage {
    val shown = if (rowsPerPage == null) rows else rows.take(rowsPerPage)
    return TimelinePage(
        model = copy(rows = shown),
        legend = if (legend.isVisible) legendItems(shown, region) else StableList(emptyList()),
        count = if (rowsPerPage == null) 1 else Math.ceilDiv(rows.size, rowsPerPage),
    )
}
