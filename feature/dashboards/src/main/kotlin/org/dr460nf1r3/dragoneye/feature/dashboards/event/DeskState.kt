package org.dr460nf1r3.dragoneye.feature.dashboards.event

import androidx.compose.runtime.Immutable

/** What the desk shows over the chart. */
@Immutable
internal data class DeskState(
    val sheet: EventSheet? = null,
    val notice: AnnotationNotice? = null,
)
