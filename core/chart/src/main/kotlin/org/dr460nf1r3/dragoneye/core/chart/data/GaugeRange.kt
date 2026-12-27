package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.CellValue
import org.dr460nf1r3.dragoneye.core.chart.format.absoluteSteps
import org.dr460nf1r3.dragoneye.core.chart.format.numberText
import org.dr460nf1r3.dragoneye.core.chart.format.severityOf
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

/** A part of a gauge or a bar with one meaning, from 0 to 1. The [label] is the value at its start. */
internal data class GaugeRange(
    val start: Float,
    val end: Float,
    val severity: Severity,
    val label: String?,
)

/**
 * The thresholds as parts of the range of the value. A step outside the range has no part.
 * Ported from packages/grafana-ui/src/components/RadialGauge/ThresholdsBar.tsx of Grafana 13.4.0 (Apache-2.0).
 */
internal fun ReducedValue.gaugeRanges(): List<GaugeRange> {
    val range = field.range
    val thresholds = field.options.thresholds
    val steps = thresholds?.absoluteSteps(range).orEmpty()
    val starts = steps.map { step -> shareOf(step.start) }
    val ranges =
        steps.mapIndexed { index, step ->
            GaugeRange(
                start = starts[index],
                end = starts.getOrElse(index + 1) { 1f },
                severity = severityOf(step.color),
                label =
                    step.start?.takeIf { it > range.min && it < range.max }?.let {
                        startLabel(it, thresholds?.mode)
                    },
            )
        }
    return ranges.filter { it.start < it.end }
}

private fun ReducedValue.startLabel(
    start: Double,
    mode: Thresholds.Mode?,
): String =
    if (mode == Thresholds.Mode.PERCENTAGE) {
        numberText((start - field.range.min) / (field.range.max - field.range.min) * PERCENT) + "%"
    } else {
        field.display.show(CellValue.Number(start)).text
    }

private const val PERCENT = 100

private fun ReducedValue.shareOf(value: Double?): Float =
    if (value == null) {
        0f
    } else {
        ((value - field.range.min) / (field.range.max - field.range.min))
            .coerceIn(minimumValue = 0.0, maximumValue = 1.0)
            .toFloat()
    }

/** The filled part, from 0 to 1. */
internal val ReducedValue.share: Float get() = display.share.coerceIn(minimumValue = 0.0, maximumValue = 1.0).toFloat()
