package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.absoluteSteps
import org.dr460nf1r3.dragoneye.core.chart.format.numberText
import org.dr460nf1r3.dragoneye.core.chart.format.severityOf
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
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
internal fun PanelField.gaugeRanges(): List<GaugeRange> {
    val thresholds = options.thresholds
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

/** The parts of a bar that has the colours of the thresholds. A bar with a ramp has the colour of its value. */
internal fun PanelField.barRanges(): List<GaugeRange> = if (display.isRamp) emptyList() else gaugeRanges()

private fun PanelField.startLabel(
    start: Double,
    mode: Thresholds.Mode?,
): String =
    if (mode == Thresholds.Mode.PERCENTAGE) {
        numberText((start - range.min) / (range.max - range.min) * PERCENT) + "%"
    } else {
        display.show(CellValue.Number(start)).text
    }

private const val PERCENT = 100

internal fun PanelField.shareOf(value: Double?): Float =
    if (value == null) {
        0f
    } else {
        ((value - range.min) / (range.max - range.min))
            .coerceIn(minimumValue = 0.0, maximumValue = 1.0)
            .toFloat()
    }

/** The filled part, from 0 to 1. */
internal val ReducedValue.share: Float get() = display.share.coerceIn(minimumValue = 0.0, maximumValue = 1.0).toFloat()
