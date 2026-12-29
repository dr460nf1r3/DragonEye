package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.FieldDisplay
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.fieldName
import org.dr460nf1r3.dragoneye.core.chart.format.hueOf
import org.dr460nf1r3.dragoneye.core.chart.format.optionsFor
import org.dr460nf1r3.dragoneye.core.chart.math.AXIS_NUMBERS
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.chart.plot.drawing
import org.dr460nf1r3.dragoneye.core.dashboard.fields.without
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import kotlin.math.abs

internal const val PALETTE = "palette-classic"
private const val DEFAULT_MAX = 100.0
private const val PERCENT = 100.0
private const val SINGLE_VALUE_MARGIN = 0.1
private const val SECOND = 1000L
private val FIXED_COLORS = setOf("fixed", "shades")

/**
 * All columns of the result with their options. They share one range, so bars and gauges next to each other compare,
 * but the dashboard can give a column the range of its own values.
 * Ported from applyFieldOverrides in packages/grafana-data/src/field/fieldOverrides.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun panelFields(
    panel: Panel,
    data: PanelData,
    region: Region,
    refused: RefusedExpressions = RefusedExpressions(data.refusedRegexes),
): List<PanelField> {
    val frames = data.frames.map(Frame::withPossibleTimes)
    val numbers = frames.flatMap { frame -> frame.fields.flatMap { it.column.finiteNumbers() } }
    val rules = panel.fields.without(data.refusedRegexes)
    var index = 0
    return frames.flatMap { frame ->
        val columns = mutableListOf<PanelField>()
        frame.fields.mapTo(columns) { field ->
            val options =
                rules.optionsFor(field, frame, frames).without(data.refusedRegexes).completedFor(panel.content)
            PanelField(
                field = field,
                frame = frame,
                name = fieldName(field = field, frame = frame, allFrames = frames, options = options),
                index = if (field.column is Column.Times) 0 else index++,
                display =
                    FieldDisplay(
                        options = options,
                        range =
                            rangeOf(
                                options,
                                if (options.hasOwnRange == true) field.column.finiteNumbers() else numbers,
                            ),
                        region = region,
                        hasMilliseconds = field.column.hasMilliseconds(),
                        refused = refused,
                    ),
                ofFrame = { columns },
            )
        }
    }
}

/** The colour of a field whose value does not have one. */
internal fun PanelField.ownColor(): ChartColor {
    val color = options.color?.takeIf { it.mode in FIXED_COLORS }
    return color?.fixed?.let(::hueOf)?.let { ChartColor.Hue(it) } ?: ChartColor.Slot(index)
}

private fun FieldOptions.completedFor(content: PanelContent): FieldOptions =
    when (content) {
        is PanelContent.TimeSeries -> copy(color = color ?: FieldColor(PALETTE, null))
        is PanelContent.StateTimeline -> withBlocks(lineWidth = 0)
        is PanelContent.Gauge -> withFullPercentage()
        is PanelContent.Stat, is PanelContent.BarGauge, is PanelContent.Table -> this
        is PanelContent.Plot -> content.drawing().completed(this)
        is PanelContent.Text, is PanelContent.Diagram, is PanelContent.Listing, is PanelContent.Unsupported -> this
    }

private fun FieldOptions.withFullPercentage(): FieldOptions {
    val full = mapOf("percent" to PERCENT, "percentunit" to 1.0)[unit]
    return if (full == null) this else copy(min = min ?: 0.0, max = max ?: full)
}

private fun rangeOf(
    options: FieldOptions,
    numbers: List<Double>,
): Bounds {
    val min = (options.min ?: numbers.minOrNull() ?: 0.0).coerceIn(AXIS_NUMBERS)
    val max = (options.max ?: numbers.maxOrNull() ?: DEFAULT_MAX).coerceIn(AXIS_NUMBERS)
    val margin = (abs(min) * SINGLE_VALUE_MARGIN).takeIf { min - it < min } ?: 1.0
    return when {
        min < max -> Bounds(min = min, max = max)
        min > max -> Bounds(min = max, max = min)
        min == 0.0 -> Bounds(min = 0.0, max = DEFAULT_MAX)
        else -> Bounds(min = min - margin, max = max + margin)
    }
}

private fun Column.finiteNumbers(): List<Double> =
    if (this is Column.Numbers) values.mapNotNull { value -> value?.takeIf(Double::isFinite) } else emptyList()

private fun Column.hasMilliseconds(): Boolean =
    this is Column.Times && epochMilliseconds.any { it != null && it % SECOND != 0L }
