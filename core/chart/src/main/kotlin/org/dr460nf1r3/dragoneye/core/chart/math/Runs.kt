package org.dr460nf1r3.dragoneye.core.chart.math

import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Gaps

private const val MIN_REGULAR_SAMPLES = 3

/**
 * Adds a missing value where a regular query has no sample. Prometheus leaves out the time of a missing sample, so
 * a line would hide the outage. The same is true for the time until the [end]. Samples at irregular times have no step
 * that could be missing. A dashboard can choose the [longest] step instead, which counts for all samples.
 * Ported from packages/grafana-data/src/transformations/transformers/nulls/nullInsertThreshold.ts of
 * Grafana 13.4.0 (Apache-2.0), but the step comes from the samples and not from the query.
 */
internal fun <T> List<TimedValue<T>>.withMissingSamples(
    end: Long = Long.MIN_VALUE,
    longest: Long = 0,
): List<TimedValue<T>> {
    val distances = zipWithNext { sample, next -> next.time - sample.time }
    val step = distances.minOrNull() ?: 0
    val isRegular = size >= MIN_REGULAR_SAMPLES && step > 0 && distances.all { it % step == 0L }
    return when {
        longest > 0 -> fillGaps(longest, end)
        isRegular -> fillGaps(step, end)
        else -> this
    }
}

private fun <T> List<TimedValue<T>>.fillGaps(
    step: Long,
    end: Long,
): List<TimedValue<T>> =
    flatMapIndexed { index, sample ->
        val expected = sample.time + step
        val next = getOrNull(index + 1)?.time ?: end
        val isGap = next > expected
        if (isGap) listOf(sample, TimedValue(expected, null)) else listOf(sample)
    }

/**
 * The parts of a line without a gap. A value that is not a finite number counts as a missing one.
 * Ported from packages/grafana-data/src/transformations/transformers/nulls/nullToUndefThreshold.ts of
 * Grafana 13.4.0 (Apache-2.0).
 */
internal fun List<TimedValue<Extent>>.runs(gaps: Gaps): List<List<PlotPoint>> {
    val runs = mutableListOf<MutableList<PlotPoint>>()
    var isMissing = true
    forEach { sample ->
        val point = sample.toPlotPoint()
        if (point != null) {
            val previous = runs.lastOrNull()?.last()
            val isNext = previous != null && (!isMissing || gaps.connect(before = previous.time, after = point.time))
            if (isNext) runs.last().add(point) else runs.add(mutableListOf(point))
        }
        isMissing = point == null
    }
    return runs
}

private fun TimedValue<Extent>.toPlotPoint(): PlotPoint? =
    value
        ?.takeIf { it.base.isFinite() && it.top.isFinite() }
        ?.let { PlotPoint(time = time, base = it.base, top = it.top) }

private fun Gaps.connect(
    before: Long,
    after: Long,
): Boolean =
    when (this) {
        Gaps.Open -> false
        Gaps.Connected -> true
        is Gaps.ConnectedBelow -> after - before < milliseconds
    }

/**
 * Without the missing samples between two values that the [gaps] connect. Missing samples at the end stay.
 * Ported from packages/grafana-data/src/transformations/transformers/nulls/nullToUndefThreshold.ts of
 * Grafana 13.4.0 (Apache-2.0).
 */
internal fun <T> List<TimedValue<T>>.bridged(gaps: Gaps): List<TimedValue<T>> {
    val kept = mutableListOf<TimedValue<T>>()
    val missing = mutableListOf<TimedValue<T>>()
    forEach { sample ->
        if (sample.value == null) {
            missing += sample
        } else {
            val previous = kept.lastOrNull()
            if (previous == null || !gaps.connect(before = previous.time, after = sample.time)) kept += missing
            missing.clear()
            kept += sample
        }
    }
    return kept + missing
}
