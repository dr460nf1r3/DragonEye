package org.dr460nf1r3.dragoneye.core.chart.math

/**
 * Where the items leave space. [BETWEEN] has none at the two ends, and [AROUND] has the half of a gap there.
 * Ported from public/app/plugins/panel/barchart/distribute.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal enum class Distribution {
    BETWEEN,
    AROUND,
    ;

    /** The places of [count] items that together fill the [share] of the length. */
    fun slots(
        count: Int,
        share: Double,
    ): List<Slot> {
        val space = 1 - share
        val gap =
            when (this) {
                BETWEEN -> if (count > 1) space / (count - 1) else 0.0
                AROUND -> space / count
            }
        val start = if (this == AROUND) gap / 2 else 0.0
        return List(count) { Slot(start = start + it * (share / count + gap), size = share / count) }
    }
}
