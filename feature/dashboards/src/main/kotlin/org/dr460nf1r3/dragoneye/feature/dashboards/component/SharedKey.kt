package org.dr460nf1r3.dragoneye.feature.dashboards.component

import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey

/** A part of a screen that becomes another screen. */
internal sealed interface SharedKey {
    /** A starred dashboard is in the list two times, as a card and as a row of its folder. */
    data class DashboardItem(
        val uid: String,
        val isRow: Boolean,
    ) : SharedKey

    data class PanelCard(
        val uid: String,
        val panel: String,
    ) : SharedKey
}

/** The part of the list that becomes this dashboard. */
internal val DashboardKey.listItem: SharedKey get() = SharedKey.DashboardItem(uid = uid, isRow = isFromRow)
