package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.displayOf
import org.dr460nf1r3.dragoneye.core.chart.format.severityOf
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import kotlin.math.round
import kotlin.math.sqrt

private const val DEFAULT_DIAMETER = 5.0
private const val DEFAULT_LARGEST = 100.0

// The eye cannot tell more steps of a ramp, and each colour is calculated one time.
private const val RAMP_STEPS = 64

/**
 * The size and the colour of each point, which can come from fields of their own.
 * Ported from prepData and fieldValueColors in public/app/plugins/panel/xychart/scatter.ts of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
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

    private val coloredMappings =
        series.color
            ?.run { options.mappings.orEmpty() }
            .orEmpty()
            .filter { it.display.color != null }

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
        return when (val color = cell?.let(::colorOf)) {
            null -> series.ownColor
            is ChartColor.Ramp -> color.copy(share = round(color.share * RAMP_STEPS) / RAMP_STEPS)
            is ChartColor.Slot, is ChartColor.Hue, is ChartColor.Meaning -> color
        }
    }

    // If one mapping has a colour, only the mappings decide. Grey says that none of them fits.
    private fun colorOf(cell: CellValue): ChartColor? =
        when {
            coloredMappings.isNotEmpty() -> {
                val color = coloredMappings.displayOf(cell)?.color
                ChartColor.Meaning(if (color == null) Severity.NEUTRAL else severityOf(color))
            }

            cell == CellValue.Missing -> {
                null
            }

            else -> {
                colorDisplay?.run { show(cell).color }
            }
        }
}
