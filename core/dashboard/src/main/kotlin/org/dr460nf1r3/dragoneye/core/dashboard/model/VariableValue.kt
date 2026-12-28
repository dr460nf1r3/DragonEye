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

    /** The value of [Variable.Filters]. The [groups] are the labels by which the user groups the queries. */
    @Serializable
    public data class Filtered(
        val filters: List<LabelFilter>,
        val groups: List<String> = emptyList(),
    ) : VariableValue
}
