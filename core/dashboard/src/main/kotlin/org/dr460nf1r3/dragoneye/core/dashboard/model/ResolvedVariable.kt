package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

@Serializable
public data class ResolvedVariable(
    val variable: Variable,
    val options: List<VariableOption>,
    val value: VariableValue,
)
