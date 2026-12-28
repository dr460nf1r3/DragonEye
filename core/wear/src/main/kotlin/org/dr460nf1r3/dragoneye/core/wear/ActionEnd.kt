package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.Profile

/** The [change] is null if the alerts are as they were. */
internal data class ActionEnd(
    val answer: WatchAnswer,
    val change: Change? = null,
) {
    /** What Alertmanager has now, or can have if nobody knows the end. */
    data class Change(
        val profile: Profile,
        val alert: Fingerprint,
        val isUndo: Boolean,
    )
}
