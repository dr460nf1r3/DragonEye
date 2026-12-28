package org.dr460nf1r3.dragoneye.feature.alerts.action

import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId

/** The write that takes an action back. */
internal sealed interface Undo {
    data class Expire(
        val id: SilenceId,
    ) : Undo

    /** An action on a silence that existed before must not expire it. */
    data class Restore(
        val silence: Silence,
    ) : Undo
}
