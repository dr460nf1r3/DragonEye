package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.text.TextLayoutResult
import org.dr460nf1r3.dragoneye.core.chart.format.FieldDisplay
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.math.AxisLength
import org.dr460nf1r3.dragoneye.core.chart.math.LinearScale
import org.dr460nf1r3.dragoneye.core.chart.math.NumberPlaces
import org.dr460nf1r3.dragoneye.core.chart.math.clean
import org.dr460nf1r3.dragoneye.core.chart.math.stepDecimals
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue

private const val MAX_TRIES = 4

/** The numbers below a plot as the [display] of their field shows them. */
internal class NumberPlaceLabels(
    private val places: NumberPlaces,
    private val display: FieldDisplay,
) : PlaceLabels {
    fun textOf(place: Long): String = display.show(CellValue.Number(clean(places.valueAt(place)))).text

    override fun labelsOf(
        frame: PlotFrame,
        text: PlotText,
        width: Float,
    ): List<Pair<Float, TextLayoutResult>> =
        fitting(frame = frame, text = text, distance = text.pixels(LABEL_DISTANCE), tries = MAX_TRIES)
            .asSequence()
            .mapNotNull { (value, label) -> places.placeOf(value)?.let { frame.xOf(it) to label } }
            .within(width)

    // The length of a label depends on the distance of the ticks, so a longer label needs another try.
    private fun fitting(
        frame: PlotFrame,
        text: PlotText,
        distance: Float,
        tries: Int,
    ): List<Pair<Double, TextLayoutResult>> {
        val size = AxisLength(length = frame.area.width.toDouble(), minimumDistance = distance.toDouble())
        val axis = places.ticks(frame.window, size)
        val decimals = if (axis.scale is LinearScale) axis.stepDecimals() else null
        val labels = axis.ticks.map { it to text.measure(display.show(CellValue.Number(it), decimals).text) }
        val needed = labels.maxOf { (_, label) -> label.size.width } + text.pixels(LABEL_DISTANCE)
        return if (needed <= distance || tries == 0) {
            labels
        } else {
            fitting(frame = frame, text = text, distance = needed, tries = tries - 1)
        }
    }
}
