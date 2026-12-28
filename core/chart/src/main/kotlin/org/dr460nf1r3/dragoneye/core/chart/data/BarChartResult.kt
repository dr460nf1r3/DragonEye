package org.dr460nf1r3.dragoneye.core.chart.data

/** The bars of a result, or the reason why it has none. */
internal sealed interface BarChartResult {
    data class Ready(
        val model: BarChartModel,
    ) : BarChartResult

    enum class Unusable : BarChartResult { NO_DATA, NO_CATEGORIES, NO_NUMBERS }
}
