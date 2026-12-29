package org.dr460nf1r3.dragoneye.feature.silences.list

import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceChange

/** What the server did not do, so the user can try it again. */
internal sealed interface RefusedChange {
    data class Extend(
        val silence: Silence,
        val period: SilencePeriod,
    ) : RefusedChange

    data class End(
        val silence: Silence,
    ) : RefusedChange

    data class Undo(
        val change: SilenceChange,
    ) : RefusedChange
}
