package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

@Serializable
public data class DashboardItems(
    val sections: List<Section>,
    /** What each link gives to the dashboard that it opens. */
    val start: DashboardStart = DashboardStart(),
) : PanelItems {
    @Serializable
    public data class Section(
        val kind: Kind,
        /** Null if the app cannot know them. */
        val dashboards: List<Entry>?,
    )

    @Serializable
    public data class Entry(
        val uid: String,
        val title: String,
        val folder: String?,
    )

    public enum class Kind { STARRED, RECENT, FOUND }
}
