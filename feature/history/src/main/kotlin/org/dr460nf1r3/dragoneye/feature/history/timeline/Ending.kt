package org.dr460nf1r3.dragoneye.feature.history.timeline

import java.time.Instant

/** How an occurrence ended, as far as the relay and Alertmanager know it. */
internal sealed interface Ending {
    data class Resolved(
        val at: Instant,
    ) : Ending

    /** Alertmanager says that the alert still fires. */
    data object Firing : Ending

    /** The alert does not fire, but the relay received no end. This is normal for an alert that ends while silenced. */
    data object Missed : Ending

    /** The relay received no end, and Alertmanager did not answer. */
    data object Unchecked : Ending
}
