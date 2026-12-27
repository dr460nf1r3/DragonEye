package org.dr460nf1r3.dragoneye.feature.dashboards.component

/** A part of a screen that becomes another screen. */
internal sealed interface SharedKey {
    data class DashboardCard(
        val uid: String,
    ) : SharedKey

    data class PanelCard(
        val uid: String,
        val panel: String,
    ) : SharedKey
}
