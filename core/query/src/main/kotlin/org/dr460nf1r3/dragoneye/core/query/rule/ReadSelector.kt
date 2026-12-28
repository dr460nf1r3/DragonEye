package org.dr460nf1r3.dragoneye.core.query.rule

import org.dr460nf1r3.dragoneye.core.query.promql.SeriesSelector
import org.dr460nf1r3.dragoneye.core.query.promql.contradicts

/** Series that an expression reads through its [origin], which is another selector if a recording rule is between. */
internal data class ReadSelector(
    val selector: SeriesSelector,
    val origin: SeriesSelector,
)

/** The recording rule can read more series than the origin shows, so both selectors must permit the [labels]. */
internal fun ReadSelector.permits(labels: Map<String, String>): Boolean =
    !selector.contradicts(labels) && !origin.contradicts(labels)
