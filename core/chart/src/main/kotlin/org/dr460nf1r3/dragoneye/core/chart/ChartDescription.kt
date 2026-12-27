package org.dr460nf1r3.dragoneye.core.chart

/** The text alternative of a chart: the name of each series with its last, lowest and highest value. */
public data class ChartDescription(
    val title: String,
    val series: List<Series>,
) {
    /** The [lowest] and the [highest] value are null if the series only has one value or no numbers. */
    public data class Series(
        val name: String,
        val last: String,
        val lowest: String?,
        val highest: String?,
    )
}
