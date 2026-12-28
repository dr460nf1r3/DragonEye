package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** A link at the top of a dashboard, as its author wrote it. Its texts can have variables in them. */
@Serializable
public data class DashboardLink(
    val title: String,
    val target: Target,
    /** True if the other dashboard gets the period of this one. */
    val hasTime: Boolean,
    /** True if the other dashboard gets the values of the variables. */
    val hasVariables: Boolean,
) {
    @Serializable
    public sealed interface Target {
        @Serializable
        public data class Address(
            val url: String,
        ) : Target

        /** All dashboards that have each of the [tags]. */
        @Serializable
        public data class Tagged(
            val tags: List<String>,
        ) : Target
    }
}
