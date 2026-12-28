package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineModel
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineStyle
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.draw.TimePlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.TimelineScene
import org.dr460nf1r3.dragoneye.core.chart.draw.drawTimeAxis
import org.dr460nf1r3.dragoneye.core.chart.draw.drawTimeline
import org.dr460nf1r3.dragoneye.core.chart.format.Region

private const val LEGEND_ITEMS = 8
private const val MIN_ROW_LINES = 1.7f
private val AXIS_GAP = 4.dp

/**
 * One row for each series, below each other. Many rows scroll above the time axis. A panel in a dashboard has no
 * gestures for the pages, so it only has the first one. Full screen has all rows.
 */
@Composable
internal fun StateTimelinePanel(
    page: TimelinePage,
    style: TimelineStyle,
    region: Region,
    modifier: Modifier = Modifier,
) {
    ChartWithLegend(isEmpty = page.model.rows.isEmpty(), modifier = modifier) {
        TimelinePlot(model = page.model, style = style, region = region, modifier = Modifier.fillMaxWidth().weight(1f))
        if (page.count > 1) LegendText(stringResource(R.string.chart_first_page, page.count))
        if (page.legend.isNotEmpty()) CompactLegend(page.legend, LEGEND_ITEMS)
    }
}

/** The rows with their time axis. The [input] gets the place of a row, because it turns a touch into a time. */
@Composable
internal fun TimelinePlot(
    model: TimelineModel,
    style: TimelineStyle,
    region: Region,
    modifier: Modifier = Modifier,
    maxRowHeight: Dp = Dp.Infinity,
    cursor: () -> Long? = { null },
    input: @Composable (PlotFrame) -> Modifier = { Modifier },
) {
    PlotBox(modifier) { box, text, colors ->
        val density = LocalDensity.current
        val lineHeight = with(density) { text.lineHeight.toDp() }
        val axisHeight = lineHeight + AXIS_GAP
        val height =
            with(density) {
                val rowHeight =
                    ((box.height.toDp() - axisHeight) / model.rows.size)
                        .coerceAtMost(maxRowHeight)
                        .coerceAtLeast(lineHeight * MIN_ROW_LINES)
                (rowHeight * model.rows.size).roundToPx().toFloat()
            }
        Calculated(
            model,
            style,
            region,
            text,
            colors,
            box.width,
            height,
            calculate = {
                TimelineScene(
                    model = model,
                    style = style,
                    labels = TimePlaceLabels(region),
                    size = Size(width = box.width, height = height),
                    text = text,
                    colors = colors,
                )
            },
        ) { scene ->
            Column(input(scene.frame)) {
                Canvas(
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .fillMaxWidth()
                        .height(with(density) { scene.size.height.toDp() }),
                ) {
                    drawTimeline(scene, cursor(), colors)
                }
                Canvas(Modifier.fillMaxWidth().height(axisHeight)) {
                    drawTimeAxis(scene, top = AXIS_GAP.toPx(), color = colors.quietText)
                }
            }
        }
    }
}
