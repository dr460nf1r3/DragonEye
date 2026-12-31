package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.MAX_ROW_HEIGHT
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineModel
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineStyle
import org.dr460nf1r3.dragoneye.core.chart.data.shownWindow
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.draw.TimePlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.TimelineScene
import org.dr460nf1r3.dragoneye.core.chart.draw.drawEventStrip
import org.dr460nf1r3.dragoneye.core.chart.draw.drawNames
import org.dr460nf1r3.dragoneye.core.chart.draw.drawTimeAxis
import org.dr460nf1r3.dragoneye.core.chart.draw.drawTimeline
import org.dr460nf1r3.dragoneye.core.chart.draw.eventScene
import org.dr460nf1r3.dragoneye.core.chart.draw.movedTo
import org.dr460nf1r3.dragoneye.core.chart.draw.stripHeight
import org.dr460nf1r3.dragoneye.core.chart.event.EventMarks
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.ui.share.PictureNeeds
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private const val LEGEND_ITEMS = 8
private const val MIN_ROW_LINES = 1.7f
private val AXIS_GAP = 4.dp

/**
 * One row for each series, below each other, and the number of the rows that have no space. A panel in a dashboard has
 * no gestures of its own, because they would stop the dashboard. Full screen has all rows.
 */
@Composable
internal fun StateTimelinePanel(
    page: TimelinePage,
    style: TimelineStyle,
    region: Region,
    modifier: Modifier = Modifier,
    marks: EventMarks? = null,
) {
    ChartWithLegend(isEmpty = page.model.rows.isEmpty(), modifier = modifier) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val line = with(LocalDensity.current) { rememberPlotText().lineHeight.toDp() }
            val strip = marks.stripHeight
            val rowsHeight = maxHeight - line - AXIS_GAP - strip
            PictureNeeds { DpSize(width = 0.dp, height = line * MIN_ROW_LINES * page.model.rows.size - rowsHeight) }
            val shown = page.rowsIn(rowsHeight, line)
            val model = remember(page, shown) { page.model.run { copy(rows = rows.take(shown)) } }
            Column {
                TimelinePlot(
                    model = model,
                    style = style,
                    region = region,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    marks = marks,
                    isScrolling = false,
                )
                MoreItems(count = page.rowsAfter(shown), worst = page.worstAfter(shown))
            }
        }
        if (page.legend.isNotEmpty()) CompactLegend(page.legend, LEGEND_ITEMS)
    }
}

/** The rows of a whole screen and what their colours mean. */
@Composable
internal fun LargeTimelinePlot(
    page: TimelinePage,
    style: TimelineStyle,
    region: Region,
    cursor: () -> Long?,
    modifier: Modifier = Modifier,
    window: LongRange = page.model.shownWindow,
    marks: EventMarks? = null,
    input: @Composable (PlotFrame) -> Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap), modifier = modifier) {
        TimelinePlot(
            model = page.model,
            style = style,
            region = region,
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
            window = window,
            marks = marks,
            maxRowHeight = MAX_ROW_HEIGHT,
            cursor = cursor,
            input = input,
        )
        if (page.legend.isNotEmpty()) CompactLegend(page.legend, LEGEND_ITEMS)
    }
}

// The line with the number of the other rows needs space too.
private fun TimelinePage.rowsIn(
    height: Dp,
    line: Dp,
): Int {
    val least = line * MIN_ROW_LINES
    val count = model.rows.size
    val isComplete = rowsAfter(count) == 0 && least * count <= height
    return if (isComplete) count else ((height - line) / least).toInt().coerceIn(1..count)
}

/**
 * The rows with their time axis in the [window], which is newer than the [model] while the user moves the chart. The
 * [input] gets the place of a row, because it turns a touch into a time. If the plot [isScrolling], a row has at least
 * the height that its text needs.
 */
@Composable
internal fun TimelinePlot(
    model: TimelineModel,
    style: TimelineStyle,
    region: Region,
    modifier: Modifier = Modifier,
    window: LongRange = model.shownWindow,
    marks: EventMarks? = null,
    maxRowHeight: Dp = Dp.Infinity,
    isScrolling: Boolean = true,
    cursor: () -> Long? = { null },
    input: @Composable (PlotFrame) -> Modifier = { Modifier },
) {
    PlotBox(modifier) { box, text, colors ->
        val density = LocalDensity.current
        val lineHeight = with(density) { text.lineHeight.toDp() }
        val axisHeight = lineHeight + AXIS_GAP
        val stripHeight = marks.stripHeight
        val rowsHeight = with(density) { box.height.toDp() } - axisHeight - stripHeight
        val height =
            with(density) {
                val rowHeight =
                    (rowsHeight / model.rows.size)
                        .coerceAtMost(maxRowHeight)
                        .coerceAtLeast(if (isScrolling) lineHeight * MIN_ROW_LINES else 1.dp)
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
            marks,
            calculate = {
                val scene =
                    TimelineScene(
                        model = model,
                        style = style,
                        labels = TimePlaceLabels(region),
                        size = Size(width = box.width, height = height),
                        text = text,
                        colors = colors,
                    )
                scene to density.eventScene(marks ?: EventMarks(), scene.frame, colors)
            },
        ) { (scene, events) ->
            val visible = minOf(a = scene.size.height, b = with(density) { rowsHeight.toPx() })
            val below = Modifier.fillMaxWidth().movedTo(window, scene.frame.endingAt(0f))
            Column(input(scene.frame.endingAt(visible))) {
                Box(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState(), enabled = isScrolling),
                ) {
                    val rows = Modifier.fillMaxWidth().height(with(density) { scene.size.height.toDp() })
                    Canvas(rows) { drawNames(scene, colors.quietText) }
                    Canvas(rows.movedTo(window, scene.frame)) {
                        drawTimeline(scene = scene, events = events, cursor = cursor(), colors = colors)
                    }
                }
                Canvas(below.height(stripHeight)) {
                    drawEventStrip(events, top = 0f, surface = colors.surface)
                }
                Canvas(below.height(axisHeight)) {
                    drawTimeAxis(scene, top = AXIS_GAP.toPx(), color = colors.quietText)
                }
            }
        }
    }
}

private fun PlotFrame.endingAt(bottom: Float) = PlotFrame(area.copy(bottom = bottom), window, margin)
