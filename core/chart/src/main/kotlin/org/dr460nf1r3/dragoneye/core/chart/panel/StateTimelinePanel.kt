package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineModel
import org.dr460nf1r3.dragoneye.core.chart.draw.EventScene
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotText
import org.dr460nf1r3.dragoneye.core.chart.draw.drawCursorOnBlocks
import org.dr460nf1r3.dragoneye.core.chart.draw.drawEventStrip
import org.dr460nf1r3.dragoneye.core.chart.draw.drawEvents
import org.dr460nf1r3.dragoneye.core.chart.draw.drawTimelineRow
import org.dr460nf1r3.dragoneye.core.chart.draw.eventStripHeight
import org.dr460nf1r3.dragoneye.core.chart.draw.rememberEventScene
import org.dr460nf1r3.dragoneye.core.chart.draw.timeLabelsOf
import org.dr460nf1r3.dragoneye.core.chart.event.EventMarks
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

private const val LEGEND_ITEMS = 8
private const val MAX_NAME_SHARE = 0.35f
private const val MIN_ROW_LINES = 1.7f
private val NAME_GAP = 8.dp
private val AXIS_GAP = 4.dp

/** One row for each series, below each other. Many rows scroll above the time axis. */
@Composable
internal fun StateTimelinePanel(
    model: TimelineModel,
    content: PanelContent.StateTimeline,
    region: Region,
    marks: EventMarks,
    modifier: Modifier = Modifier,
) {
    ChartWithLegend(isEmpty = model.rows.isEmpty(), modifier = modifier) {
        TimelinePlot(
            model = model,
            content = content,
            region = region,
            modifier = Modifier.fillMaxWidth().weight(1f),
            marks = marks,
        )
        if (content.legend.isVisible) {
            CompactLegend(remember(model) { legendItems(model.rows) }, LEGEND_ITEMS)
        }
    }
}

/** The rows with their time axis. The [input] gets the place of a row, because it turns a touch into a time. */
@Composable
internal fun TimelinePlot(
    model: TimelineModel,
    content: PanelContent.StateTimeline,
    region: Region,
    modifier: Modifier = Modifier,
    marks: EventMarks = EventMarks(),
    maxRowHeight: Dp = Dp.Infinity,
    cursor: () -> Long? = { null },
    input: @Composable (PlotFrame) -> Modifier = { Modifier },
) {
    val text = rememberPlotText()
    BoxWithConstraints(modifier) {
        val width = constraints.maxWidth.toFloat()
        val names =
            remember(model, text, width) {
                StableList(model.rows.map { text.measure(it.field.name, width * MAX_NAME_SHARE) })
            }
        val density = LocalDensity.current
        val lineHeight = with(density) { text.lineHeight.toDp() }
        val stripHeight = with(density) { eventStripHeight(marks.rows).toDp() }
        val axisHeight = lineHeight + AXIS_GAP
        val rowsHeight = maxHeight - axisHeight - stripHeight
        val rowHeight =
            (rowsHeight / model.rows.size)
                .coerceAtMost(maxRowHeight)
                .coerceAtLeast(lineHeight * MIN_ROW_LINES)
        val left = names.maxOf { it.size.width } + with(density) { NAME_GAP.toPx() }
        val visible = with(density) { (rowHeight * model.rows.size).coerceAtMost(rowsHeight).toPx() }
        val frame = PlotFrame(rowArea(index = 0, left = left, width = width, height = visible), model.window)
        val events = rememberEventScene(marks, frame, rememberChartColors())
        Column(input(frame)) {
            TimelineRows(
                model = model,
                names = names,
                content = content,
                left = left,
                text = text,
                events = events,
                cursor = cursor,
                modifier =
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .fillMaxWidth()
                        .height(rowHeight * model.rows.size),
            )
            TimelineEvents(events, Modifier.fillMaxWidth().height(stripHeight))
            TimelineAxis(
                frame = frame,
                region = region,
                text = text,
                modifier = Modifier.fillMaxWidth().height(axisHeight),
            )
        }
    }
}

@Composable
private fun TimelineRows(
    model: TimelineModel,
    names: StableList<TextLayoutResult>,
    content: PanelContent.StateTimeline,
    left: Float,
    text: PlotText,
    events: EventScene,
    cursor: () -> Long?,
    modifier: Modifier = Modifier,
) {
    val colors = rememberChartColors()
    Canvas(modifier) {
        val height = size.height / model.rows.size
        model.rows.zip(names).forEachIndexed { index, (row, name) ->
            val area = rowArea(index = index, left = left, width = size.width, height = height)
            drawText(name, colors.quietText, Offset(x = 0f, y = area.center.y - name.size.height / 2))
            drawTimelineRow(
                row = row,
                frame = PlotFrame(area, model.window),
                content = content,
                text = text,
                colors = colors,
            )
        }
        val plot =
            PlotFrame(Rect(left = left, top = 0f, right = size.width, bottom = size.height), model.window)
        drawEvents(events, plot.area, edge = colors.surface)
        cursor()?.let { time -> drawCursorOnBlocks(x = plot.xOf(time), area = plot.area, colors = colors) }
    }
}

@Composable
private fun TimelineEvents(
    events: EventScene,
    modifier: Modifier = Modifier,
) {
    val colors = rememberChartColors()
    Canvas(modifier) { drawEventStrip(events, top = 0f, surface = colors.surface) }
}

@Composable
private fun TimelineAxis(
    frame: PlotFrame,
    region: Region,
    text: PlotText,
    modifier: Modifier = Modifier,
) {
    val colors = rememberChartColors()
    Canvas(modifier) {
        val labels = timeLabelsOf(frame = frame, region = region, text = text, width = size.width)
        for ((middle, label) in labels) {
            drawText(label, colors.quietText, Offset(x = middle - label.size.width / 2, y = AXIS_GAP.toPx()))
        }
    }
}

private fun rowArea(
    index: Int,
    left: Float,
    width: Float,
    height: Float,
): Rect = Rect(left = left, top = index * height, right = maxOf(a = width, b = left + 1), bottom = (index + 1) * height)
