package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** One entry of the annotations of a dashboard. */
@Serializable
public data class AnnotationQuery(
    val name: String,
    val color: String,
    val isOn: Boolean,
    /** True if the dashboard shows no switch for the query. The query can still be on. */
    val isHidden: Boolean,
    /** True for the query that shows what users write on the dashboard. */
    val isBuiltIn: Boolean,
    val source: Source,
    /** Null means all panels. */
    val panels: PanelChoice? = null,
) {
    @Serializable
    public sealed interface Source {
        /** The annotations of the dashboard itself. */
        @Serializable
        public data class ThisDashboard(
            val limit: Int,
        ) : Source

        /** Annotations of the organisation. */
        @Serializable
        public data class Tagged(
            val tags: List<String>,
            /** True if one of the [tags] is enough. */
            val isAnyEnough: Boolean,
            val limit: Int,
        ) : Source

        /** Each period in which a series is above zero is one annotation. */
        @Serializable
        public data class Prometheus(
            val sourceUid: String,
            val expression: String,
            val step: String? = null,
            val titleFormat: String? = null,
            val textFormat: String? = null,
            /** The names of the labels that become tags. */
            val tagLabels: List<String> = emptyList(),
            /** True if the value of a sample is the time of the annotation. */
            val isValueTime: Boolean = false,
        ) : Source

        /** The app does not run the query. */
        @Serializable
        public data object Unsupported : Source
    }

    @Serializable
    public data class PanelChoice(
        val ids: List<Long>,
        val isExcluding: Boolean,
    )
}
