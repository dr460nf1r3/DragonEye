package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.timeLabel
import org.dr460nf1r3.dragoneye.core.chart.format.timeLabels
import org.dr460nf1r3.dragoneye.core.chart.math.AxisLength
import org.dr460nf1r3.dragoneye.core.chart.math.TimeDetail
import org.dr460nf1r3.dragoneye.core.chart.math.TimeTicks
import org.dr460nf1r3.dragoneye.core.chart.math.timeTicks

// The space that Grafana leaves between two labels.
private val LABEL_DISTANCE = 18.dp

/** The labels of the time axis with the middle of each one. The panel would cut a label outside its [width]. */
internal fun timeLabelsOf(
    frame: PlotFrame,
    region: Region,
    text: PlotText,
    width: Float,
): List<Pair<Float, TextLayoutResult>> {
    val ticks = ticksFor(frame, region, text)
    return ticks.times
        .asSequence()
        .zip(timeLabels(ticks, region).asSequence())
        .map { (time, label) -> frame.xOf(time) to text.measure(label) }
        .filter { (middle, label) -> middle + label.size.width / 2 <= width }
        .filter { (middle, label) -> middle >= label.size.width / 2 }
        .toList()
}

// The length of a label depends on the distance of the ticks, so a longer label needs another try.
private fun ticksFor(
    frame: PlotFrame,
    region: Region,
    text: PlotText,
): TimeTicks {
    val length = maxOf(a = frame.area.width, b = 1f).toDouble()
    val candidates =
        listOf(TimeDetail.MINUTE, TimeDetail.HOUR, TimeDetail.MILLISECOND).map { detail ->
            val distance = text.widthOf(timeLabel(frame.window.first, detail, region)) + text.pixels(LABEL_DISTANCE)
            timeTicks(frame.window, AxisLength(length = length, minimumDistance = distance.toDouble()), region.zone) to
                distance
        }
    val fitting =
        candidates.firstOrNull { (ticks, distance) ->
            text.widthOf(timeLabel(frame.window.first, ticks.detail, region)) + text.pixels(LABEL_DISTANCE) <= distance
        }
    return (fitting ?: candidates.last()).first
}
