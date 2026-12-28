package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.ui.status.Severity

/** The text alternative of a chart: the name of each series with its last, lowest and highest value. */
internal data class ChartDescription(
    val title: String,
    val series: List<Series>,
    val annotations: Int = 0,
    val firing: List<String> = emptyList(),
) {
    /**
     * The [lowest] and the [highest] value are null if the series only has one value or no numbers. The [severity] is
     * what the chart says with a colour and a shape. Only a series of states has a [course].
     */
    data class Series(
        val name: String,
        val last: String,
        val lowest: String? = null,
        val highest: String? = null,
        val severity: Severity? = null,
        val course: Course? = null,
    )

    /**
     * How the states changed. The [since] is null if the last state is there from the start of the chart. The [earlier]
     * ones begin with the newest, and [more] changes are not in the list.
     */
    data class Course(
        val since: String?,
        val earlier: List<State>,
        val more: Int,
    )

    /** An empty [text] is a time without data. */
    data class State(
        val text: String,
        val from: String,
    )
}
