package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The annotations that Grafana stores. The names of the options are in `panel/annolist/panelcfg.cue` of Grafana. */
@Serializable
public data class AnnotationListContent(
    val limit: Int = 10,
    /** An annotation needs all of them. They can have variables in them. */
    val tags: List<String> = emptyList(),
    /** Only the annotations of this dashboard. */
    val isOfDashboard: Boolean = false,
    /** Only the annotations in the period of the panel. */
    val isInPeriod: Boolean = false,
    val hasAuthor: Boolean = true,
    val hasTime: Boolean = true,
    val hasTags: Boolean = true,
    /** A touch also opens the panel that the annotation belongs to. */
    val isOpeningPanel: Boolean = true,
    /** How much time a touch shows before the annotation, for example `10m`. */
    val before: String = "10m",
    val after: String = "10m",
) : PanelContent.Listing {
    override val hasResult: Boolean get() = false
}
