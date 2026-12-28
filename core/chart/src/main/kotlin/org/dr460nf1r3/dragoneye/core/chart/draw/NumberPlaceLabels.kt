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
        text
            .fittingLabels { distance -> labelsWith(distance, frame, text) }
            .asSequence()
            .mapNotNull { (value, label) -> places.placeOf(value)?.let { frame.xOf(it) to label } }
            .within(width)

    private fun labelsWith(
        distance: Float,
        frame: PlotFrame,
        text: PlotText,
    ): List<Pair<Double, TextLayoutResult>> {
        val size = AxisLength(length = frame.area.width.toDouble(), minimumDistance = distance.toDouble())
        val axis = places.ticks(frame.window, size)
        val decimals = if (axis.scale is LinearScale) axis.stepDecimals() else null
        return axis.ticks.map { it to text.measure(display.show(CellValue.Number(it), decimals).text) }
    }
}
