package org.dr460nf1r3.dragoneye.feature.dashboards.listing

/** What a tap in a list panel does. */
internal sealed interface ListingAction {
    /** Opens the alerts that have all of the [labels]. */
    data class OpenAlerts(
        val labels: Map<String, String>,
    ) : ListingAction

    /** Alertmanager only knows alerts that fire, so the other rules open in the list of the rules. */
    data class OpenRule(
        val name: String,
    ) : ListingAction
}
