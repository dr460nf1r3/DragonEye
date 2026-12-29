package org.dr460nf1r3.dragoneye.core.dashboard.model

import org.dr460nf1r3.dragoneye.core.model.StackError

/** Why a variable has no options and keeps its value. */
public sealed interface VariableProblem {
    public data class Failed(
        val error: StackError,
    ) : VariableProblem

    /** The app cannot ask a data source of this [type]. */
    public data class OtherSource(
        val type: String,
    ) : VariableProblem
}
