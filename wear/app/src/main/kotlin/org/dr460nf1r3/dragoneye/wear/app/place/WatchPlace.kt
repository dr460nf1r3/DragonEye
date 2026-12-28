package org.dr460nf1r3.dragoneye.wear.app.place

import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint

/** A screen that the user can go back from. */
internal sealed interface WatchPlace {
    data object Alerts : WatchPlace

    data object Profiles : WatchPlace

    /** On top while there is a state of an action. It comes and goes with that, so nothing opens it. */
    data object Action : WatchPlace

    data class Alert(
        val fingerprint: Fingerprint,
    ) : WatchPlace
}
