package org.dr460nf1r3.dragoneye.core.chart.event

import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor

/** The end is null for a point in time. */
internal data class AnnotationMark(
    val start: Long,
    val end: Long?,
    val color: ChartColor,
)
