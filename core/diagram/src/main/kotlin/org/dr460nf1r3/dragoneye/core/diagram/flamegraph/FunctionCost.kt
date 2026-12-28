package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.runtime.Immutable

/** The costs of all calls of one function. [later] is the total in the second profile of a comparison. */
@Immutable
internal data class FunctionCost(
    val name: String,
    val own: Double,
    val total: Double,
    val later: Double? = null,
)
