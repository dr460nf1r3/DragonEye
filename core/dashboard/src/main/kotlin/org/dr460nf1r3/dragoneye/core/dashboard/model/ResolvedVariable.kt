package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
public data class ResolvedVariable(
    val variable: Variable,
    val options: List<VariableOption>,
    val value: VariableValue,
    /** Null if the options are complete. A snapshot does not keep it. */
    @Transient
    val problem: VariableProblem? = null,
)
