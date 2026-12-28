package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.alerts.ACTIVE_STATES
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.feature.alerts.R

/** A button of the state filter. */
internal enum class StateChoice(
    @get:StringRes val title: Int,
    val states: Set<AlertState>,
) {
    ACTIVE(R.string.alerts_active, ACTIVE_STATES),
    SILENCED(R.string.alerts_silenced, setOf(AlertState.SILENCED)),
    INHIBITED(R.string.alerts_inhibited, setOf(AlertState.INHIBITED, AlertState.MUTED)),
}
