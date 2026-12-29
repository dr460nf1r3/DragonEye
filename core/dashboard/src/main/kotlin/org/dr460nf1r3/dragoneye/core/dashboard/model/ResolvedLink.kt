package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** A link with the values of the variables. The [title] is empty if the author gave none. */
@Serializable
public data class ResolvedLink(
    val title: String,
    val target: Target,
) {
    @Serializable
    public sealed interface Target {
        /** The [url] always starts with `https://` or `http://`. */
        @Serializable
        public data class Browser(
            val url: String,
        ) : Target

        @Serializable
        public data class OneDashboard(
            val uid: String,
            val start: DashboardStart,
        ) : Target

        /** The dashboards that have each of the [tags], without the one that has the link. */
        @Serializable
        public data class Dashboards(
            val tags: List<String>,
            val start: DashboardStart,
        ) : Target

        /** The [address] leads neither to a dashboard nor to a web page, so the app does not open it. */
        @Serializable
        public data class Refused(
            val address: String,
        ) : Target
    }
}
