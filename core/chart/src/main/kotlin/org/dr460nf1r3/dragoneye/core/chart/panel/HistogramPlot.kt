package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.HistogramBuckets
import org.dr460nf1r3.dragoneye.core.chart.data.HistogramModel
import org.dr460nf1r3.dragoneye.core.chart.draw.BarPaths
import org.dr460nf1r3.dragoneye.core.chart.draw.BucketEdgeLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.NumberPlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.PlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotLayout
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotText
import org.dr460nf1r3.dragoneye.core.chart.draw.SeriesShape
import org.dr460nf1r3.dragoneye.core.chart.draw.bucketBars
import org.dr460nf1r3.dragoneye.core.chart.draw.drawAllSeries
import org.dr460nf1r3.dragoneye.core.chart.draw.drawBucketMark
import org.dr460nf1r3.dragoneye.core.chart.draw.drawGrid
import org.dr460nf1r3.dragoneye.core.chart.draw.drawPlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.drawValueLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.lineStroke
import org.dr460nf1r3.dragoneye.core.chart.draw.plotLayout
import org.dr460nf1r3.dragoneye.core.chart.draw.visibleSidesOf
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

private val BAR_GAP = 1.dp
private val NO_LABELS = PlaceLabels { _, _, _ -> emptyList() }

/**
 * The bars of a histogram in the [window] of its axis. The count axis stays the same in each window, so that the
 * heights of the bars can be compared.
 */
@Composable
internal fun HistogramPlot(
    model: HistogramModel,
    window: LongRange,
    modifier: Modifier = Modifier,
    cursor: () -> Long? = { null },
    input: @Composable (PlotFrame) -> Modifier = { Modifier },
) {
    SeriesPlot(
        modifier = modifier,
        input = input,
        inputs = StableList(listOf(model, window)),
        layoutOf = { size, text ->
            plotLayout(model = model.bars, size = size, labels = NO_LABELS, text = text)
                .showing(window = window, model = model, size = size, text = text)
        },
        window = window,
        frame = { layout, colors ->
            drawGrid(layout, colors)
            drawValueLabels(layout, colors)
        },
        data = { layout, colors ->
            drawAllSeries(layout, colors)
            drawPlaceLabels(layout, colors)
            layout.frame.columnAt(cursor(), model.buckets)?.let { drawBucketMark(it, colors) }
        },
    )
}

// The mark has the height of the plot, because a bar can be very low.
private fun PlotFrame.columnAt(
    place: Long?,
    buckets: HistogramBuckets,
): Rect? =
    place
        ?.let(buckets::indexAt)
        ?.let { visibleSidesOf(buckets.starts[it]..buckets.ends[it], gap = 0f) }
        ?.let { area.copy(left = it.start, right = it.endInclusive) }

private fun PlotLayout.showing(
    window: LongRange,
    model: HistogramModel,
    size: Size,
    text: PlotText,
): PlotLayout {
    val frame = PlotFrame(frame.area, window)
    val buckets = model.buckets
    val labels = buckets.edges?.let(::BucketEdgeLabels) ?: NumberPlaceLabels(buckets.places, model.limitDisplay)
    return copy(
        frame = frame,
        timeLabels = labels.labelsOf(frame = frame, text = text, width = size.width),
        shapes =
            axes.flatMap { axis ->
                axis.axis.series.map { series ->
                    val bars =
                        bucketBars(
                            series = series,
                            buckets = buckets,
                            frame = frame,
                            scale = axis.values.scale,
                            gap = text.pixels(BAR_GAP),
                        )
                    SeriesShape(
                        line = Path(),
                        area = Path(),
                        bars = BarPaths(bars, text),
                        points = emptyList(),
                        stroke = series.lineStroke(text),
                    )
                }
            },
    )
}
