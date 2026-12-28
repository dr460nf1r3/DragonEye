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

/**
 * The rows that a dashboard shows. Each row keeps the colours that it has in full screen.
 * Ported from public/app/plugins/panel/state-timeline/hooks.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun TimelineModel.firstPage(
    rowsPerPage: Int?,
    legend: LegendOptions,
    region: Region,
): TimelinePage {
    val size = rowsPerPage?.takeIf { it > 0 }
    val shown = if (size == null) rows else rows.take(size)
    return TimelinePage(
        model = copy(rows = shown),
        legend = if (legend.isVisible) legendItems(shown, region) else StableList(emptyList()),
        count = if (size == null) 1 else Math.ceilDiv(rows.size, size),
    )
}
