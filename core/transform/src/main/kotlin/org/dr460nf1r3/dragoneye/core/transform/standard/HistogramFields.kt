package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field

/** The limits of each bucket, and a column of [counts] for each series. */
public data class HistogramFields(
    val xMin: Field,
    val xMax: Field,
    val counts: List<Field>,
)
