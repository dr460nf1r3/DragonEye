package org.dr460nf1r3.dragoneye.core.chart.event

/** The place of a range below the plot, from the left edge of the plot. */
internal data class RegionBox(
    val left: Float,
    val width: Float,
)

/**
 * A range that is too short to see or touch gets the [minimum] width around its middle.
 *
 * Ported from Grafana 13.4.0 (AGPL-3.0-only), `getAnnoRegionBoxStyle` in
 * `public/app/plugins/panel/timeseries/plugins/utils.ts`.
 */
internal fun regionBox(
    plotWidth: Float,
    left: Float,
    right: Float,
    minimum: Float,
): RegionBox {
    val start = maxOf(a = 0f, b = left)
    val width = minOf(a = plotWidth, b = right) - start
    return if (width < minimum) {
        RegionBox(left = maxOf(a = 0f, b = start - (minimum - width) / 2), width = minimum)
    } else {
        RegionBox(left = start, width = width)
    }
}
