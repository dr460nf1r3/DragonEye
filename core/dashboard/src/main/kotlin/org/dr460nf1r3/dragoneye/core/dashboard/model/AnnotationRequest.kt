package org.dr460nf1r3.dragoneye.core.dashboard.model

/** One query for annotations, with all variables replaced. The [panel] has the time and the step, but no target. */
public data class AnnotationRequest(
    val query: AnnotationQuery,
    val dashboardUid: String,
    val panel: PanelRequest,
)
