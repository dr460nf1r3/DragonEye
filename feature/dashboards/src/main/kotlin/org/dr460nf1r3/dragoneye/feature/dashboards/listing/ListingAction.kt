package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink

/** What a tap in a list panel does. */
internal sealed interface ListingAction {
    data class OpenLink(
        val link: ResolvedLink,
        /** The panel of this dashboard that opens after the link. */
        val panel: PanelKey? = null,
    ) : ListingAction

    /** The app can ask the [host] for a feed from now on. */
    data class PermitFeed(
        val host: String,
    ) : ListingAction

    /** Opens a screen of another module. */
    sealed interface Leave : ListingAction

    /** Opens the alerts that have all of the [labels]. */
    data class OpenAlerts(
        val labels: Map<String, String>,
    ) : Leave

    /** Alertmanager only knows alerts that fire, so the other rules open in the list of the rules. */
    data class OpenRule(
        val name: String,
    ) : Leave
}
