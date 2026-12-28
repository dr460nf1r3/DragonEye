package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.THRESHOLD_COLORS
import org.dr460nf1r3.dragoneye.core.chart.format.activeStep
import org.dr460nf1r3.dragoneye.core.chart.format.displayOf
import org.dr460nf1r3.dragoneye.core.chart.format.isNotANumber
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.math.StateSpan
import org.dr460nf1r3.dragoneye.core.chart.math.TimedValue
import org.dr460nf1r3.dragoneye.core.chart.math.sampleSpans
import org.dr460nf1r3.dragoneye.core.chart.math.stateSpans
import org.dr460nf1r3.dragoneye.core.chart.math.withMissingSamples
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column

/**
 * One row for each field. With a [step] each sample is a block of its own. Numbers become the ranges of their
 * thresholds if equal values are merged.
 * Ported from public/app/core/components/TimelineChart/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun timelineRows(
    fields: List<PanelField>,
    window: LongRange,
    isMergingEqualValues: Boolean,
    region: Region,
    step: Long? = null,
): List<TimelineRow> {
    val slots = mutableMapOf<String, Int>()
    return fields.filter { !it.isHidden && it.field.column !is Column.Times && it.frame.times() != null }.map { field ->
        val states = field.states(isMergingEqualValues, region)
        val samples =
            field
                .timedCells()
                .withMissingSamples(window.last)
                .map { (time, cell) -> TimedValue(time, states(cell ?: CellValue.Missing)) }
        val isMerged = step == null
        val spans = if (isMerged) stateSpans(samples, window.last, isMergingEqualValues) else sampleSpans(samples, step)
        TimelineRow(
            field = field,
            spans = spans.map { span -> span.withOwnColor { text -> slots.getOrPut(text) { slots.size } } },
        )
    }
}

private fun StateSpan<TimelineState>.withOwnColor(slotOf: (String) -> Int): StateSpan<TimelineState> =
    if (value.color is ChartColor.Slot) copy(value = value.copy(color = ChartColor.Slot(slotOf(value.text)))) else this

private fun PanelField.states(
    isMerging: Boolean,
    region: Region,
): (CellValue) -> TimelineState? {
    val isRanged = isMerging && options.color?.mode == THRESHOLD_COLORS && field.column is Column.Numbers
    val ranges = if (isRanged) thresholdRanges(options, region) else emptyList()
    return { cell ->
        when {
            cell == CellValue.Missing || cell.isNotANumber() -> mappedStateOf(cell)
            ranges.isEmpty() -> stateOf(cell)
            else -> rangeOf(cell, ranges)
        }
    }
}

// Without a text of the dashboard the time has no state, so an outage stays visible as a gap.
private fun PanelField.mappedStateOf(cell: CellValue): TimelineState? =
    options.mappings
        .orEmpty()
        .displayOf(cell)
        ?.let { stateOf(cell) }

private fun PanelField.rangeOf(
    cell: CellValue,
    ranges: List<TimelineState>,
): TimelineState? {
    val number = (cell as? CellValue.Number)?.value
    val thresholds = options.thresholds
    return if (number == null || thresholds == null) {
        null
    } else {
        ranges
            .getOrNull(
                thresholds.steps.indexOf(thresholds.activeStep(value = number, share = display.show(cell).share)),
            )
    }
}

private fun PanelField.stateOf(cell: CellValue): TimelineState {
    val display = display.show(cell)
    return TimelineState(
        text = display.text,
        color = display.color ?: ownColor(),
    )
}
