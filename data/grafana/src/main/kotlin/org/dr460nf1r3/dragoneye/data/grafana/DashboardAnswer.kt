package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationRights
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardNotice

/** A dashboard as the server gave it, with what it takes from its folder and its organization. */
internal data class DashboardAnswer(
    val text: String,
    val choice: SharedChoice? = null,
    val shared: SharedVariables = SharedVariables(),
    val notices: Set<DashboardNotice> = emptySet(),
    val annotationRights: AnnotationRights = AnnotationRights(),
)
