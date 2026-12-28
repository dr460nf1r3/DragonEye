package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.absoluteSteps
import org.dr460nf1r3.dragoneye.core.chart.format.percentText
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.math.AxisLength
import org.dr460nf1r3.dragoneye.core.chart.math.AxisLimits
import org.dr460nf1r3.dragoneye.core.chart.math.Extent
import org.dr460nf1r3.dragoneye.core.chart.math.LinearScale
import org.dr460nf1r3.dragoneye.core.chart.math.TickSteps
import org.dr460nf1r3.dragoneye.core.chart.math.TimedValue
import org.dr460nf1r3.dragoneye.core.chart.math.ValueAxis
import org.dr460nf1r3.dragoneye.core.chart.math.linearAxis
import org.dr460nf1r3.dragoneye.core.chart.math.logAxis
import org.dr460nf1r3.dragoneye.core.chart.math.stepDecimals
import org.dr460nf1r3.dragoneye.core.chart.math.symmetricLogAxis
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Placement
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.ThresholdStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds

/** One value axis with the series that belong to it. */
internal class ChartAxis(
    val key: AxisKey,
    val series: List<ChartSeries>,
) {
    private val field = series.first().field
    private val decimals = field.options.decimals

    /** The series that have a shape of their own. */
    val drawnSeries: List<ChartSeries> = series.filterNot { it.isMark }

    val isHidden: Boolean = key.style.placement == Placement.HIDDEN

    /** Null if the panel does not draw the thresholds. */
    val thresholdStyle: ThresholdStyle? =
        series.map { it.thresholdStyle() }.firstOrNull { it != null && it != ThresholdStyle.OFF }

    fun valueAxis(
        window: LongRange,
        size: AxisLength,
    ): ValueAxis {
        val values = series.asSequence().flatMap { it.valuesIn(window) }
        return when (val scale = key.style.scale) {
            is Scale.Logarithmic -> {
                logAxis(values = values, limits = limits(), size = size, base = scale.base)
            }

            is Scale.SymmetricLogarithmic -> {
                symmetricLogAxis(
                    values = values,
                    limits = limits(),
                    size = size,
                    base = scale.base,
                    linearThreshold = scale.linearThreshold,
                )
            }

            Scale.Linear, null -> {
                linearAxis(
                    values = values,
                    limits = limits(),
                    size = size,
                    steps = if (key.unit in BINARY_UNIT_IDS) TickSteps.BINARY else TickSteps.DECIMAL,
                )
            }
        }
    }

    fun labels(axis: ValueAxis): List<String> {
        val digits = if (axis.scale is LinearScale) axis.stepDecimals() else null
        return axis.ticks.map { tick ->
            if (key.isPercentStacked) {
                percentText(tick, digits)
            } else {
                field.display.show(CellValue.Number(tick), digits).text
            }
        }
    }

    /** The steps with the values of the [axis], from the lowest one. */
    fun thresholds(axis: ValueAxis): List<Thresholds.Step> =
        if (thresholdStyle == null) {
            emptyList()
        } else {
            field.options.thresholds
                ?.absoluteSteps(axis.scale.bounds)
                .orEmpty()
        }

    // The parts of a stack fill the whole axis, so its limits do not come from the unit.
    private fun limits(): AxisLimits =
        AxisLimits(
            min = key.min,
            max = key.max,
            softMin = key.style.softMin ?: if (key.isPercentStacked && key.min == null) 0.0 else null,
            softMax = key.style.softMax ?: if (key.isPercentStacked && key.max == null) 1.0 else null,
            isCentered = key.style.hasCenteredZero == true,
            isWhole = decimals == 0 && !key.isPercentStacked,
        )
}

internal fun ChartSeries.valuesIn(window: LongRange): Sequence<Double> =
    extents
        .asSequence()
        .filter { it.time in window }
        .mapNotNull(TimedValue<Extent>::value)
        .map { it.top }

internal fun ChartSeries.thresholdStyle(): ThresholdStyle? = field.options.graph?.thresholds
