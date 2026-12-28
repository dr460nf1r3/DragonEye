package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.ui.status.Severity

/** What the colours of all bars say. It is made with the model, because it reads each value. */
internal class BarStates private constructor(
    private val seriesColors: Map<BarSeries, ChartColor>,
    private val worst: List<Severity?>,
) {
    /** The colour of the [series], if all of its bars have the same. */
    fun colorOf(series: BarSeries): ChartColor = seriesColors.getValue(series)

    /** The worst state of the categories that are not [shown]. */
    fun worstOutside(shown: IntRange): Severity? = worst.filterIndexed { index, _ -> index !in shown }.worst()

    companion object {
        fun forBars(
            series: List<BarSeries>,
            categories: Int,
            colorOf: ((category: Int) -> ChartColor?)?,
        ): BarStates {
            val worst = arrayOfNulls<Severity>(categories)
            val colors =
                series.associateWith { single ->
                    if (colorOf == null && !single.field.display.hasColors) {
                        single.field.ownColor()
                    } else {
                        val found = mutableSetOf<ChartColor>()
                        for (category in (0 until categories).filter { single.valueAt(it) != null }) {
                            val color = colorOf?.invoke(category) ?: single.colorAt(category)
                            worst[category] = listOf(worst[category], color.severity).worst()
                            found += color
                        }
                        found.singleOrNull() ?: ChartColor.Several
                    }
                }
            return BarStates(colors, worst.asList())
        }
    }
}
