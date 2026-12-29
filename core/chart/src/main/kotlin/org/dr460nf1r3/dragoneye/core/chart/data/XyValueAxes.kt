package org.dr460nf1r3.dragoneye.core.chart.data

/**
 * The vertical axes of an XY chart. All series with the same unit share one, also those without a unit.
 * Ported from prepConfig in public/app/plugins/panel/xychart/scatter.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal class XyValueAxes(
    series: List<XySeries>,
) {
    private val names = series.map { it.y.name }
    private val keys = series.groupBy(::unitOf).mapValues { (_, members) -> sharedKey(members) }

    fun axisOf(series: XySeries): AxisKey = keys.getValue(unitOf(series))

    private fun unitOf(series: XySeries): String? =
        series.y.options.unit
            ?.ifEmpty { null }

    // The first series has the scale, the widest limits win, and so does the first title.
    // Ported from optMinMax and merge in packages/grafana-ui/src/components/uPlot/config/UPlotScaleBuilder.ts and
    // UPlotAxisBuilder.ts of Grafana 13.4.0 (Apache-2.0).
    private fun sharedKey(series: List<XySeries>): AxisKey {
        val options = series.map { it.y.options }
        return axisKeyOf(options.first(), isPercentStacked = false).copy(
            min = options.mapNotNull { it.min }.minOrNull(),
            max = options.mapNotNull { it.max }.maxOrNull(),
            title = options.firstNotNullOfOrNull { axisNameOf(it.axis.label, names) },
        )
    }
}
