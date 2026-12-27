package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.asText
import org.dr460nf1r3.dragoneye.core.chart.format.severityOf
import org.dr460nf1r3.dragoneye.core.chart.format.unitFormatOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds

private const val PERCENT = "percent"

/**
 * The name and the colour of each step of the thresholds.
 * Ported from getThresholdItems in public/app/core/components/TimelineChart/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun thresholdRanges(
    options: FieldOptions,
    region: Region,
): List<TimelineState> {
    val steps = options.thresholds?.steps.orEmpty()
    val isPercentage = options.thresholds?.mode == Thresholds.Mode.PERCENTAGE
    val format = unitFormatOf(if (isPercentage) PERCENT else options.unit, region)
    return steps.mapIndexed { index, step ->
        val next = steps.getOrNull(index + 1)?.start
        val start = step.start ?: Double.NEGATIVE_INFINITY
        val isLowest = start == Double.NEGATIVE_INFINITY && next != null
        val text = format.format(if (isLowest) next else start, options.decimals).asText()
        TimelineState(
            text = if (isLowest) "< $text" else "$text+",
            color = ChartColor.Meaning(severityOf(step.color)),
        )
    }
}
