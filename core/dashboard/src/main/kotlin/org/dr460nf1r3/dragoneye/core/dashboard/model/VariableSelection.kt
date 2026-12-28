package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The values that the user selected, by the name of the variable. A missing name has the value of the dashboard. */
@Serializable
public data class VariableSelection(
    val values: Map<String, VariableValue> = emptyMap(),
    /** The values of the variables that belong to a section. */
    val sections: Map<SectionKey, Map<String, VariableValue>> = emptyMap(),
)
