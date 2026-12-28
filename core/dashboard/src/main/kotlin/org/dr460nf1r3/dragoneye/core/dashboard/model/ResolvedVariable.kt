package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
public data class ResolvedVariable(
    val variable: Variable,
    val options: List<VariableOption>,
    val value: VariableValue,
    /** The filters as the data source writes them, which a query can have in place of the variable. */
    val expression: String = "",
    /** Null if the options are complete. A snapshot does not keep it. */
    @Transient
    val problem: VariableProblem? = null,
    /** True until the options are there. The value can still change. */
    @Transient
    val isLoading: Boolean = false,
    /**
     * True if the dashboard does not offer the value, because the user typed it or a link gave it. A query, a link and
     * a text only get it as data, so it cannot change them.
     */
    val isFree: Boolean = false,
)
