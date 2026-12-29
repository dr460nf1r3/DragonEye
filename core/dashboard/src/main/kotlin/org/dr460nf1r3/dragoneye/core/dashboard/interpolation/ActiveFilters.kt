package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

/** A filter variable with what the user entered. */
internal data class ActiveFilters(
    val variable: Variable.Filters,
    val value: VariableValue.Filtered,
)
