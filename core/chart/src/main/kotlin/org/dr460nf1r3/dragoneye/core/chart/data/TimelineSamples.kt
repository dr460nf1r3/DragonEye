package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.math.TimedValue
import org.dr460nf1r3.dragoneye.core.chart.math.bridged
import org.dr460nf1r3.dragoneye.core.chart.math.withMissingSamples
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle

/**
 * The samples of a timeline until the [end]. A second time of a row is the end of its state, and a sample without a
 * value ends a state too. The dashboard can let a state last over missing values. The times of the ends are not the
 * steps of a query, so they do not say that a sample is missing.
 * Ported from public/app/core/components/TimelineChart/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun PanelField.timelineSamples(end: Long): List<TimedValue<CellValue>> {
    val style = options.graph
    val longest = style?.longestStepMilliseconds?.takeIf { it > 0 }
    val ends = frame.endTimes()
    val samples = if (ends == null) timedCells() else timedCells().endedAt(ends)
    val complete =
        if (ends != null && longest == null) samples else samples.withMissingSamples(end, longest = longest ?: 0)
    return complete.bridged(style?.gaps ?: GraphStyle.Gaps.Open)
}

// A state that ends when it starts, or before, is still visible, because it lasts for the shortest time.
private fun Frame.endTimes(): Set<Long>? {
    val (starts, ends) =
        fields.mapNotNull { (it.column as? Column.Times)?.epochMilliseconds }.take(2).takeIf { it.size == 2 }
            ?: return null
    return starts.zip(ends).mapNotNullTo(mutableSetOf()) { (start, end) ->
        if (start == null || end == null) null else maxOf(a = end, b = start + 1)
    }
}

private fun <T : Any> List<TimedValue<T>>.endedAt(ends: Set<Long>): List<TimedValue<T>> {
    val starts = mapTo(mutableSetOf()) { it.time }
    return (this + (ends - starts).map { TimedValue(it, null) }).sortedBy { it.time }
}
