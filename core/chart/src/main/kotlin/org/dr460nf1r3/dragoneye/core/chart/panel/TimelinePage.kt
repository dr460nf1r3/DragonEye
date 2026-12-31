package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineModel
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineRow
import org.dr460nf1r3.dragoneye.core.chart.data.worst
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

/** The rows of one page with their [legend], which is empty if the dashboard does not want one. */
@Immutable
internal class TimelinePage(
    val model: TimelineModel,
    val legend: StableList<LegendItem>,
    private val states: List<Severity?>,
) {
    /** The number of the rows that are not there if the page has only its first [shown] rows. */
    fun rowsAfter(shown: Int): Int = states.size - shown

    /** The worst state of these rows in the whole time of the panel. */
    fun worstAfter(shown: Int): Severity? = states.getOrNull(shown)
}

/**
 * The rows that a dashboard shows. Each row keeps the colours that it has in full screen.
 * Ported from public/app/plugins/panel/state-timeline/hooks.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun TimelineModel.firstPage(
    rowsPerPage: Int?,
    legend: LegendOptions,
    region: Region,
): TimelinePage {
    val shown = rowsPerPage?.takeIf { it > 0 }?.let(rows::take) ?: rows
    return TimelinePage(
        model = copy(rows = shown),
        legend = if (legend.isVisible) legendItems(shown, region) else StableList(emptyList()),
        states = rows.map { it.worstState() }.runningReduceFromEnd(),
    )
}

/** The [firstPage], or all rows in a picture. */
internal fun TimelineModel.pageFor(
    isPicture: Boolean,
    rowsPerPage: Int?,
    legend: LegendOptions,
    region: Region,
): TimelinePage =
    if (isPicture) {
        firstPage(rowsPerPage = null, legend = legend.copy(isVisible = true), region = region)
    } else {
        firstPage(rowsPerPage, legend, region)
    }

/** All rows. Only the legend says what the colours mean there, so it does not depend on the dashboard. */
internal fun TimelineModel.allRows(region: Region): TimelinePage =
    TimelinePage(model = this, legend = legendItems(rows, region), states = emptyList())

private fun TimelineRow.worstState(): Severity? = spans.map { it.value.color.severity }.worst()

// The worst state from each row to the last one.
private fun List<Severity?>.runningReduceFromEnd(): List<Severity?> =
    asReversed().runningReduce { below, state -> listOf(below, state).worst() }.asReversed()
