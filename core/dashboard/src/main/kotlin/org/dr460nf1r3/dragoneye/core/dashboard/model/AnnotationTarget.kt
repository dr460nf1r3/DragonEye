package org.dr460nf1r3.dragoneye.core.dashboard.model

/** What a new annotation belongs to. */
public sealed interface AnnotationTarget {
    public data class OfPanel(
        val dashboardUid: String,
        val panelId: Long,
    ) : AnnotationTarget

    /** Each panel of the dashboard shows it. */
    public data class OfDashboard(
        val dashboardUid: String,
    ) : AnnotationTarget

    /** Only a dashboard with an annotation query for one of its tags shows it. */
    public data object Organisation : AnnotationTarget
}
