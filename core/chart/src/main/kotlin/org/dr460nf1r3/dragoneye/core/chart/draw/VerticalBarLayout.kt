package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.TextLayoutResult
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartModel
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueVisibility

/** The axes of bars that go up. They have the values of all categories, so they stay while the chart moves. */
internal class VerticalBarLayout(
    private val model: BarChartModel,
    private val size: Size,
    private val text: PlotText,
) {
    private val height = plotHeight(size, text, linesBelow = model.names.axisLines)
    private val axes = axisLayouts(axes = model.axes, window = SINGLE_PLACE, height = height, text = text)
    val area: Rect = plotArea(axes = axes, size = size, text = text, height = height)
    val title: TextLayoutResult? = model.names.title?.let { text.measure(it, maxWidth = area.width) }

    /** The axes with the names of the categories in the [window]. */
    fun plot(
        window: LongRange,
        content: BarChartContent,
    ): PlotLayout {
        val frame = PlotFrame(area, window)
        val labels =
            CategoryPlaceLabels(
                places = model.places,
                names = model.names.labels,
                distance = content.labelDistance,
                isFromEnd = model.names.isTime || content.labelDistance < 0,
            )
        return PlotLayout(
            frame = frame,
            axes = axes,
            timeLabels =
                if (model.names.isHidden) {
                    emptyList()
                } else {
                    labels.labelsOf(frame = frame, text = text, width = size.width)
                },
            shapes = emptyList(),
        )
    }

    fun marks(
        window: LongRange,
        content: BarChartContent,
    ): List<BarMark> {
        val frame = PlotFrame(area, window)
        val half = model.places.width / 2
        return model.places.indicesIn(window.first - half..window.last + half).flatMap { category ->
            val middle = model.places.placeOf(category)
            val space = area.copy(left = frame.xOf(middle - half), right = frame.xOf(middle + half))
            BarFrame(space, isHorizontal = false).marks(
                bars = model.bars(category),
                scales = axes.map { it.values.scale },
                text = text,
                hasLabels = content.valueVisibility != ValueVisibility.NEVER,
                isStacked = model.isStacked,
            )
        }
    }
}

// The extremes of the series of a bar chart have this place.
private val SINGLE_PLACE = 0L..0L
