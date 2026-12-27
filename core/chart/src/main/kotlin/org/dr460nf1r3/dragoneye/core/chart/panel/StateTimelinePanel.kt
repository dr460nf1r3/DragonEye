package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineRow
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.draw.drawTimelineRow
import org.dr460nf1r3.dragoneye.core.chart.draw.timeLabelsOf
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent

private const val LEGEND_ITEMS = 8
private const val MAX_NAME_SHARE = 0.35f
private const val MIN_ROW_LINES = 1.7f
private val NAME_GAP = 8.dp
private val AXIS_GAP = 4.dp

/** One row for each series, below each other. Many rows scroll above the time axis. */
@Composable
internal fun StateTimelinePanel(
    rows: StableList<TimelineRow>,
    content: PanelContent.StateTimeline,
    window: LongRange,
    region: Region,
    modifier: Modifier = Modifier,
) {
    if (rows.isEmpty()) {
        PanelMessage(stringResource(R.string.chart_no_data), modifier)
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
            Timeline(
                rows = rows,
                content = content,
                window = window,
                region = region,
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
            if (content.legend.isVisible) CompactLegend(remember(rows) { legendItems(rows) }, LEGEND_ITEMS)
        }
    }
}

@Composable
private fun Timeline(
    rows: StableList<TimelineRow>,
    content: PanelContent.StateTimeline,
    window: LongRange,
    region: Region,
    modifier: Modifier = Modifier,
) {
    val text = rememberPlotText()
    val colors = rememberChartColors()
    BoxWithConstraints(modifier) {
        val width = constraints.maxWidth.toFloat()
        val names = remember(rows, text, width) { rows.map { text.measure(it.field.name, width * MAX_NAME_SHARE) } }
        val density = LocalDensity.current
        val axisHeight = with(density) { text.lineHeight.toDp() } + AXIS_GAP
        val rowHeight =
            maxOf(
                a = (maxHeight - axisHeight) / rows.size,
                b = with(density) { text.lineHeight.toDp() } * MIN_ROW_LINES,
            )
        val left = names.maxOf { it.size.width } + with(density) { NAME_GAP.toPx() }
        Column {
            Canvas(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth()
                    .height(rowHeight * rows.size),
            ) {
                rows.zip(names).forEachIndexed { index, (row, name) ->
                    val area = rowArea(index = index, left = left, width = size.width, height = rowHeight.toPx())
                    drawText(name, colors.quietText, Offset(x = 0f, y = area.center.y - name.size.height / 2))
                    drawTimelineRow(
                        row = row,
                        frame = PlotFrame(area, window),
                        visibility = content.valueVisibility,
                        text = text,
                        colors = colors,
                    )
                }
            }
            Canvas(Modifier.fillMaxWidth().height(axisHeight)) {
                val frame = PlotFrame(rowArea(index = 0, left = left, width = size.width, height = size.height), window)
                val labels = timeLabelsOf(frame = frame, region = region, text = text, width = size.width)
                for ((middle, label) in labels) {
                    drawText(label, colors.quietText, Offset(x = middle - label.size.width / 2, y = AXIS_GAP.toPx()))
                }
            }
        }
    }
}

private fun rowArea(
    index: Int,
    left: Float,
    width: Float,
    height: Float,
): Rect = Rect(left = left, top = index * height, right = maxOf(a = width, b = left + 1), bottom = (index + 1) * height)
