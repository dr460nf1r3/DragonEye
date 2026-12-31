package org.dr460nf1r3.dragoneye.core.dashboard.model

import org.dr460nf1r3.dragoneye.core.model.TimeRange

/** The newest annotations that have all [tags]. Null for no limit to one dashboard or to one period. */
public data class AnnotationListRequest(
    val limit: Int,
    val tags: List<String>,
    val dashboardUid: String?,
    val range: TimeRange?,
)
