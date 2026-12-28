package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import kotlin.math.abs

/**
 * The bars of each level for a [width]. The bar of the [focus] has all of it. Calls that are narrower than [least] are
 * grey together, and the calls below them are not visible.
 * Ported from packages/grafana-flamegraph/src/FlameGraph/rendering.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun Profile.bars(
    focus: Int?,
    width: Float,
    least: Float,
): List<List<FlameBar>> {
    val first = focus?.let(starts::get) ?: 0.0
    val scale = width / (focus?.let(::widthOf) ?: total)
    val rows = mutableListOf<MutableList<FlameBar>>()
    var call = 0
    while (call < size) {
        val start = (starts[call] - first) * scale
        val end = start + widthOf(call) * scale
        val visible = start.coerceAtLeast(0.0)..end.coerceAtMost(width.toDouble())
        val isVisible = visible.start < visible.endInclusive
        val isWide = isVisible && end - start >= least
        if (isVisible) {
            val level = levels[call]
            if (level == rows.size) rows += mutableListOf<FlameBar>()
            rows[level].add(
                bar =
                    FlameBar(
                        call = call.takeIf { isWide },
                        start = visible.start.toFloat(),
                        end = visible.endInclusive.toFloat(),
                    ),
                least = least,
            )
        }
        call = if (isWide) call + 1 else ends[call]
    }
    return rows
}

/** The call whose bar has the [place] in it, or else the nearest one. */
internal fun List<FlameBar>.nearestCall(place: Float): Int? =
    filter { it.call != null }
        .minByOrNull { bar -> abs(place - place.coerceIn(bar.start..bar.end)) }
        ?.call

private fun MutableList<FlameBar>.add(
    bar: FlameBar,
    least: Float,
) {
    val last = lastOrNull()
    val areNarrow = last?.call == null && bar.call == null
    if (last != null && areNarrow && bar.start - last.end < least) {
        this[lastIndex] = last.copy(end = bar.end)
    } else {
        add(bar)
    }
}
