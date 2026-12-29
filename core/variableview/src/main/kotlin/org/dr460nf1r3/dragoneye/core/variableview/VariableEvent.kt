package org.dr460nf1r3.dragoneye.core.variableview

import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

/** What the user does with the variables. */
public sealed interface VariableEvent {
    public data class Choose(
        val variable: VariableKey,
        val value: VariableValue,
    ) : VariableEvent

    /** Back to the values that the dashboard has in Grafana. */
    public data object Reset : VariableEvent

    /** Asks again for the options that did not load. */
    public data object Retry : VariableEvent
}
