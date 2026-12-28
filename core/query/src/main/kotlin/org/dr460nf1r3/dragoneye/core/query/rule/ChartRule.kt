package org.dr460nf1r3.dragoneye.core.query.rule

import org.dr460nf1r3.dragoneye.core.query.promql.SeriesSelector
import org.dr460nf1r3.dragoneye.core.query.promql.contradicts

/** An alerting [rule] that belongs to a chart. */
public class ChartRule internal constructor(
    public val rule: Rule.Alerting,
    private val selectors: List<SeriesSelector>,
) {
    /** False if the chart cannot show the series of an alert with these [labels], for example another instance. */
    public fun isAbout(labels: Map<String, String>): Boolean = selectors.any { !it.contradicts(labels) }
}
