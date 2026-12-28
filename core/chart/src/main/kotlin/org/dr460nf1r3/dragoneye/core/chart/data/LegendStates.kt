package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.THRESHOLD_COLORS
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column

/**
 * The ranges of the thresholds if they colour the numbers, or else each state once. A ramp has no legend.
 * Ported from public/app/core/components/TimelineChart/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun legendStates(
    rows: List<TimelineRow>,
    region: Region,
): List<TimelineState> {
    val first = rows.firstOrNull()?.field
    return when {
        first == null || first.display.isRamp -> {
            emptyList()
        }

        first.hasRanges() -> {
            thresholdRanges(first.options, region)
        }

        else -> {
            rows
                .asSequence()
                .flatMap { it.spans }
                .map { it.value }
                .distinct()
                .filter { it.text.isNotEmpty() }
                .toList()
        }
    }
}

private fun PanelField.hasRanges(): Boolean =
    field.column is Column.Numbers && options.color?.mode == THRESHOLD_COLORS && options.mappings.isNullOrEmpty() &&
        options.thresholds
            ?.steps
            .orEmpty()
            .size > 1
