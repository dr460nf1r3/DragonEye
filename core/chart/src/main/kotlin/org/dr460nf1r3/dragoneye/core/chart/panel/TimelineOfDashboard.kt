package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineModel
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineStyle
import org.dr460nf1r3.dragoneye.core.chart.data.firstPage
import org.dr460nf1r3.dragoneye.core.chart.data.pagesOf
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions

/** The first page of the rows, because a panel in a dashboard has no gestures. Full screen has all rows. */
@Composable
internal fun TimelineOfDashboard(
    model: TimelineModel,
    style: TimelineStyle,
    legend: LegendOptions,
    rowsPerPage: Int?,
    region: Region,
    modifier: Modifier = Modifier,
) {
    val page = remember(model, rowsPerPage) { model.firstPage(rowsPerPage) }
    val items =
        remember(page, legend, region) {
            if (legend.isVisible) legendItems(page.rows, region) else StableList(emptyList())
        }
    StateTimelinePanel(
        model = page,
        style = style,
        legend = items,
        region = region,
        pages = model.pagesOf(rowsPerPage),
        modifier = modifier,
    )
}
