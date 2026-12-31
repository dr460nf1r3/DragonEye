package org.dr460nf1r3.dragoneye.feature.dashboards.navigation

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft

/** What another screen writes into the form of an annotation. */
@Serializable
data class AnnotationContent(
    val draft: AnnotationDraft,
    /** The annotation that the form changes. Null for a new one. */
    val id: Long? = null,
    /** What Grafana has, because a save only writes what differs from it. */
    val before: AnnotationDraft = draft,
)
