package org.dr460nf1r3.dragoneye.feature.silences.action

import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.Profile

/** What an action did, so the user can undo it. */
internal data class SilenceChange(
    val profile: Profile,
    /** The silence that the action saved. Null if it only ended one. */
    val saved: SilenceId?,
    /** The silence that the action changed or ended. Null for a new one. */
    val before: Silence?,
)
