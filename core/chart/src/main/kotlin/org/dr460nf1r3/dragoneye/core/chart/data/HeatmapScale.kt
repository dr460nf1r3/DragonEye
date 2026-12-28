package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.FieldDisplay
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.math.AxisLength
import org.dr460nf1r3.dragoneye.core.chart.math.LinearScale
import org.dr460nf1r3.dragoneye.core.chart.math.ValueAxis
import org.dr460nf1r3.dragoneye.core.chart.math.ValueScale
import org.dr460nf1r3.dragoneye.core.chart.math.stepDecimals
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import kotlin.math.abs

private const val FEWEST_TICKS = 3

/** The vertical axis of a heatmap. All places are from 0 at the bottom of the plot to 1 at its top. */
internal class HeatmapScale(
    private val isReversed: Boolean,
    private val display: FieldDisplay,
    /** Null for buckets whose limits are numbers. */
    private val names: BucketNames?,
    private val axis: (AxisLength) -> ValueAxis,
) {
    private val scale: ValueScale = axis(AxisLength(length = 1.0, minimumDistance = 1.0)).scale

    /** Not a number if the [value] has no place on the axis. */
    fun placeOf(value: Double): Double = scale.fraction(value).let { if (isReversed) 1 - it else it }

    /** The labels with their places. */
    fun ticks(size: AxisLength): List<Pair<Double, String>> =
        if (names == null) {
            val axis = axis(size)
            val decimals = if (axis.scale is LinearScale) axis.stepDecimals() else null
            axis.ticks.map { placeOf(it) to display.show(CellValue.Number(it), decimals).text }
        } else {
            val ticks = names.ticks.map { (value, name) -> placeOf(value) to name }
            ticks.thinned(size.minimumDistance / size.length)
        }

    fun textOf(cell: HeatmapCell): String = names?.textOf(cell) ?: "${textOf(cell.low)} – ${textOf(cell.high)}"

    fun lowestOf(cell: HeatmapCell): String = names?.run { limitsOf(cell).first } ?: textOf(cell.low)

    fun highestOf(cell: HeatmapCell): String = names?.run { limitsOf(cell).second } ?: textOf(cell.high)

    private fun textOf(limit: Double) = display.show(CellValue.Number(limit)).text
}

// Each second label goes until the rest has space.
internal tailrec fun List<Pair<Double, String>>.thinned(distance: Double): List<Pair<Double, String>> {
    val isNarrow = size >= FEWEST_TICKS && abs(this[1].first - this[0].first) < distance
    return if (isNarrow) filterIndexed { index, _ -> index % 2 == 0 }.thinned(distance) else this
}
