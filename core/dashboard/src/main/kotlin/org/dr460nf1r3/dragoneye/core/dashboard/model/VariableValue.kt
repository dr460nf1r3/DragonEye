package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

@Serializable
public sealed interface VariableValue {
    @Serializable
    public data object All : VariableValue

    @Serializable
    public data class Chosen(
        val options: List<VariableOption>,
    ) : VariableValue
}
