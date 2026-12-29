package org.dr460nf1r3.dragoneye.core.query.rule

/** An alerting [rule] that belongs to a chart. */
public class ChartRule internal constructor(
    public val rule: Rule.Alerting,
    private val selectors: List<ReadSelector>,
) {
    /** False if the chart cannot show the series of an alert with these [labels], for example another instance. */
    public fun isAbout(labels: Map<String, String>): Boolean = selectors.any { it.permits(labels) }
}
