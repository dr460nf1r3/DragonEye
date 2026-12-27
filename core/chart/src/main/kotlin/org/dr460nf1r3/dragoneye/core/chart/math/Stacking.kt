package org.dr460nf1r3.dragoneye.core.chart.math

import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking

private const val SAMPLES = 100
private const val HALF = 0.5

/**
 * Puts each series on top of the ones before it in its group. Series that are mostly negative are stacked downwards. A
 * series without a value has no height where another one of its group has a value.
 * Ported from packages/grafana-ui/src/components/uPlot/utils.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun stack(
    series: List<StackedSeries>,
    mode: Stacking.Mode,
): List<List<TimedValue<Extent>>> {
    val keys = series.map { it.group?.let { group -> group to it.samples.isMostlyNegative() } }
    val stacks =
        series
            .zip(keys)
            .groupBy(keySelector = { (_, key) -> key }, valueTransform = { (stacked, _) -> stacked.samples })
            .filterKeys { it != null }
            .mapValues { (key, members) ->
                StackHeights(members, isPercent = mode == Stacking.Mode.PERCENT, isDownwards = key?.second == true)
            }
    return series.zip(keys) { single, key -> stacks[key]?.next() ?: single.samples.map { it.unstacked() } }
}

private fun TimedValue<Double>.unstacked() = TimedValue(time, value?.let { Extent(base = 0.0, top = it) })

internal fun List<TimedValue<Double>>.byTime(): Map<Long, Double> =
    mapNotNull { sample -> sample.value?.takeIf(Double::isFinite)?.let { sample.time to it } }.toMap()

private class StackHeights(
    series: List<List<TimedValue<Double>>>,
    private val isPercent: Boolean,
    isDownwards: Boolean,
) {
    private val direction = if (isDownwards) -1 else 1
    private val members = series.map { it.byTime() }
    private val times =
        series
            .asSequence()
            .flatMap { samples -> samples.map { it.time } }
            .distinct()
            .sorted()
            .toList()
    private val totals =
        times
            .associateWith { time -> members.mapNotNull { it[time] } }
            .filterValues { it.isNotEmpty() }
            .mapValues { (_, values) -> values.sum() }
    private val heights = mutableMapOf<Long, Double>()
    private var index = 0

    fun next(): List<TimedValue<Extent>> {
        val values = members[index++]
        return times.map { time ->
            val base = heights[time] ?: 0.0
            val top = base + (values[time] ?: 0.0)
            heights[time] = top
            TimedValue(
                time,
                totals[time]?.let {
                    Extent(base = shareOf(height = base, total = it), top = shareOf(height = top, total = it))
                },
            )
        }
    }

    private fun shareOf(
        height: Double,
        total: Double,
    ): Double =
        when {
            !isPercent -> height
            total == 0.0 -> 0.0
            else -> direction * height / total
        }
}

// A few values are enough to know the direction of a long series.
private fun List<TimedValue<Double>>.isMostlyNegative(): Boolean {
    val values = mapNotNull { it.value }.filter { it != 0.0 && it.isFinite() }
    val sampled = values.filterIndexed { index, _ -> index % (values.size / SAMPLES).coerceAtLeast(1) == 0 }
    return sampled.count { it < 0 } > sampled.size * HALF
}
