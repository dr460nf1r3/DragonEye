package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** Links to other dashboards. The texts of the search can have variables in them. */
@Serializable
public data class DashboardListContent(
    val hasStarred: Boolean = true,
    val hasRecent: Boolean = false,
    val hasSearch: Boolean = false,
    val hasHeadings: Boolean = true,
    val hasFolders: Boolean = true,
    /** The largest number of dashboards in each section. */
    val limit: Int = 10,
    val query: String = "",
    val tags: List<String> = emptyList(),
    val folder: Folder = Folder.Any,
    /** A link opens the dashboard with the time window of this one. */
    val hasTime: Boolean = false,
    /** A link opens the dashboard with the values of the variables of this one. */
    val hasVariables: Boolean = false,
) : PanelContent.Listing {
    override val hasResult: Boolean get() = false

    @Serializable
    public sealed interface Folder {
        @Serializable
        public data object Any : Folder

        /** The dashboards that are in no folder. */
        @Serializable
        public data object Root : Folder

        @Serializable
        public data class One(
            val uid: String,
        ) : Folder

        /** A number from Grafana 9 or older, which the search of Grafana does not have. */
        @Serializable
        public data object Outdated : Folder
    }
}
