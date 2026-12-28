package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.THRESHOLD_COLORS
import org.dr460nf1r3.dragoneye.core.chart.math.Extent
import org.dr460nf1r3.dragoneye.core.chart.math.StackedSeries
import org.dr460nf1r3.dragoneye.core.chart.math.TimedValue
import org.dr460nf1r3.dragoneye.core.chart.math.stack
import org.dr460nf1r3.dragoneye.core.chart.math.withMissingSamples
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking.Mode
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Transform

/** What a time series panel draws in the [window]. */
internal data class TimeSeriesModel(
    val series: List<ChartSeries>,
    val axes: List<ChartAxis>,
    val window: LongRange,
)

/** The number of samples, which says how long a calculation takes. */
internal val TimeSeriesModel.values: Int get() = series.sumOf { it.samples.size }

/** Without a [window] the panel shows the time of the data. */
internal fun timeSeriesModel(
    fields: List<PanelField>,
    window: LongRange?,
): TimeSeriesModel {
    val drawn =
        fields.filter { it.isDrawable() && !it.isHidden && it.frame.times() != null }.map { it to it.timedNumbers() }
    val period = windowOf(window, drawn.flatMap { (_, samples) -> samples.map { it.time } })
    val gapless = drawn.map { (field, samples) -> field to field.changed(samples, period) }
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

// The legend and the cursor still have the values from before the change.
private fun PanelField.changed(
    samples: List<TimedValue<Double>>,
    window: LongRange,
): List<TimedValue<Double>> =
    when (options.graph?.transform) {
        Transform.CONSTANT -> {
            val first = samples.firstNotNullOfOrNull { it.value }
            listOf(window.first, window.last).map { TimedValue(it, first) }
        }

        Transform.NEGATIVE_Y -> {
            samples.withGaps(this, window).map { (time, value) -> TimedValue(time, value?.unaryMinus()) }
        }

        Transform.NONE, null -> {
            samples.withGaps(this, window)
        }
    }

private fun List<TimedValue<Double>>.withGaps(
    field: PanelField,
    window: LongRange,
) = withMissingSamples(window.last, longest = field.options.graph?.longestStepMilliseconds ?: 0)

private fun PanelField.isDrawable(): Boolean = field.column is Column.Numbers || field.column is Column.Booleans

private fun PanelField.stackingMode(): Mode {
    val graph = options.graph
    return if (graph?.transform == Transform.CONSTANT) Mode.NONE else graph?.stacking?.mode ?: Mode.NONE
}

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
    val last = samples.lastOrNull { it.value != null }?.value?.let(CellValue::Number)
    val shown = last?.takeIf { options.color?.mode == THRESHOLD_COLORS || display.isRamp }?.let(display::show)
    return shown?.color ?: ownColor()
}

/** The series that have a value at the cursor. */
internal fun TimeSeriesModel.cursorSeries(): List<ChartSeries> = series.filterNot { it.field.isHiddenInTooltip }

/** The time of each sample with a value. */
internal fun TimeSeriesModel.cursorStops(): CursorStops =
    CursorStops(
        times =
            series
                .asSequence()
                .flatMap { it.samples }
                .filter { it.value != null }
                .map { it.time }
                .toList(),
        window = window,
        isSnapping = true,
    )
