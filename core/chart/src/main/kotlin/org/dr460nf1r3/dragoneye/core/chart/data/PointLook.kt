package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import kotlin.math.round
import kotlin.math.sqrt

private const val DEFAULT_DIAMETER = 5.0
private const val DEFAULT_LARGEST = 100.0

// The eye cannot tell more steps of a ramp, and each colour is calculated one time.
private const val RAMP_STEPS = 64

/** The size and the colour of each point, which can come from fields of their own. */
internal class PointLook(
    private val series: XySeries,
    private val sizes: Bounds?,
    colors: Bounds?,
) {
    private val fixed = series.y.run { options.points?.diameter } ?: DEFAULT_DIAMETER
    private val smallest = series.size?.run { options.points?.smallest } ?: DEFAULT_DIAMETER
    private val largest = series.size?.run { options.points?.largest } ?: DEFAULT_LARGEST
    private val colorDisplay =
        series.color?.run {
            val range = colors ?: display.range
            display.withOptions(options, Bounds(min = options.min ?: range.min, max = options.max ?: range.max))
        }

    fun pointsOf(
        rows: List<Int>,
        axis: XyAxis,
    ): List<XyPoint> =
        rows.mapNotNull { row ->
            axis.placeOf(series.x.numberAt(row) ?: Double.NaN)?.let { place ->
                XyPoint(
                    row = row,
                    place = place,
                    value = series.y.numberAt(row) ?: 0.0,
                    diameter = diameterAt(row),
                    color = colorAt(row),
                )
            }
        }

    // The area and not the diameter shows the value, because the eye compares areas.
    private fun diameterAt(row: Int): Double {
        val value = series.size?.numberAt(row)
        return when {
            series.size == null || sizes == null || sizes.min == sizes.max -> fixed
            value == null || !value.isFinite() -> smallest
            else -> sqrt(smallest * smallest + share(value, sizes) * (largest * largest - smallest * smallest))
        }
    }

    private fun share(
        value: Double,
        range: Bounds,
    ) = (value - range.min) / (range.max - range.min)

    private fun colorAt(row: Int): ChartColor {
        val cell = series.color?.run { field.column.cellAt(row) }
        val color = if (cell == null || cell == CellValue.Missing) null else colorDisplay?.run { show(cell).color }
        return when (color) {
            null -> series.ownColor
            is ChartColor.Ramp -> color.copy(share = round(color.share * RAMP_STEPS) / RAMP_STEPS)
            is ChartColor.Slot, is ChartColor.Hue, is ChartColor.Meaning -> color
        }
    }
}
