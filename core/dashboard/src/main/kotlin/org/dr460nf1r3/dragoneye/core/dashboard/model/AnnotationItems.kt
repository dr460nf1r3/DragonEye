package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

@Serializable
public data class AnnotationItems(
    val rows: List<Row>,
) : PanelItems {
    @Serializable
    public data class Row(
        val annotation: ChartEvent.Annotation,
        /** The dashboard of the annotation at its time. Null for an annotation without a time. */
        val target: ResolvedLink.Target.OneDashboard?,
        /** The panel of this dashboard that opens too. */
        val panel: PanelKey? = null,
    )
}
