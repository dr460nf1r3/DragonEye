package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.CellValue
import org.dr460nf1r3.dragoneye.core.chart.math.Extent
import org.dr460nf1r3.dragoneye.core.chart.math.StackedSeries
import org.dr460nf1r3.dragoneye.core.chart.math.TimedValue
import org.dr460nf1r3.dragoneye.core.chart.math.stack
import org.dr460nf1r3.dragoneye.core.chart.math.withMissingSamples
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking.Mode
import kotlin.math.abs

private val VALUE_COLORS = setOf("thresholds")

/** What a time series panel draws in the [window]. */
internal data class TimeSeriesModel(
    val series: List<ChartSeries>,
    val axes: List<ChartAxis>,
    val window: LongRange,
)

/** Without a [window] the panel shows the time of the data. */
internal fun timeSeriesModel(
    fields: List<PanelField>,
    window: LongRange?,
): TimeSeriesModel {
    val drawn = fields.filter { it.isDrawable() && it.frame.times() != null }.map { it to it.timedNumbers() }
    val period = windowOf(window, drawn.flatMap { (_, samples) -> samples.map { it.time } })
    val gapless = drawn.map { (field, samples) -> field to samples.withMissingSamples(period.last) }
    val normal = gapless.extents(Mode.NORMAL)
    val percent = gapless.extents(Mode.PERCENT)
    val series =
        drawn.mapIndexed { index, (field, samples) ->
            val isPercent = field.stackingMode() == Mode.PERCENT
            ChartSeries(
                field = field,
                color = field.seriesColor(samples),
                style = field.options.graph.toSeriesStyle(),
                axis = axisKeyOf(field.options, isPercent),
                samples = samples,
                extents = if (isPercent) percent[index] else normal[index],
            )
        }
    return TimeSeriesModel(
        series = series,
        axes = series.groupBy { it.axis }.map { (key, members) -> ChartAxis(key, members) },
        window = period,
    )
}

private fun PanelField.isDrawable(): Boolean = field.column is Column.Numbers || field.column is Column.Booleans

private fun PanelField.stackingMode(): Mode = options.graph?.stacking?.mode ?: Mode.NONE

private fun List<Pair<PanelField, List<TimedValue<Double>>>>.extents(mode: Mode): List<List<TimedValue<Extent>>> =
    stack(
        series =
            map { (field, samples) ->
                StackedSeries(samples, group = if (field.stackingMode() == mode) field.stackKey() else null)
            },
        mode = mode,
    )

private fun PanelField.stackKey(): StackKey {
    val style = options.graph.toSeriesStyle()
    return StackKey(
        group = options.graph?.stacking?.group,
        axis = axisKeyOf(options, isPercentStacked = false),
        drawing = style.drawing,
        interpolation = style.interpolation,
    )
}

// Such a mode gives each value a colour, and the last value is the one that matters now.
private fun PanelField.seriesColor(samples: List<TimedValue<Double>>): ChartColor {
    val last = samples.lastOrNull { it.value != null }?.value
    val severity =
        last
            ?.takeIf { options.color?.mode in VALUE_COLORS }
            ?.let { display.show(CellValue.Number(it)).severity }
    return severity?.let { ChartColor.Meaning(it) } ?: ownColor()
}

/** The time of the sample that is the closest to the finger, or null without one in the window. */
internal fun TimeSeriesModel.nearestTime(time: Long): Long? =
    series
        .asSequence()
        .flatMap { it.samples }
        .filter { it.value != null && it.time in window }
        .minByOrNull { abs(it.time - time) }
        ?.time
