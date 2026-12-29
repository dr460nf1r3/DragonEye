package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.model.Outcome

/** The query that the data source gets. It fails if the query refuses a value. */
internal fun Interpolation.expression(
    text: String,
    isLogQl: Boolean = false,
): String = (query(text, if (isLogQl) QueryLanguage.LOGQL else QueryLanguage.PROMQL) as Outcome.Success).value
