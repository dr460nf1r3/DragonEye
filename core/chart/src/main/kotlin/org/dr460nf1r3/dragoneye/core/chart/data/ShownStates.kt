package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.ui.status.Severity

private val FROM_BEST = listOf(Severity.OK, Severity.NEUTRAL, Severity.INFO, Severity.WARNING, Severity.CRITICAL)

/** The state that a chart must not hide behind the others. Null without a state that is worse than OK. */
public fun Iterable<Severity?>.worst(): Severity? =
    filterNotNull().filter { it != Severity.OK }.maxByOrNull(FROM_BEST::indexOf)
