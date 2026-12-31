package org.dr460nf1r3.dragoneye.feature.dashboards.component

import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardOrigin

/** A part of a screen that becomes another screen. */
internal sealed interface SharedKey {
    data class DashboardItem(
        val uid: String,
        val origin: DashboardOrigin,
    ) : SharedKey

    data class PanelCard(
        val uid: String,
        val panel: String,
    ) : SharedKey
}

/** The part of the list that becomes this dashboard. */
internal val DashboardKey.listItem: SharedKey get() = SharedKey.DashboardItem(uid = uid, origin = origin)
