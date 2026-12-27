package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** How a panel turns a series into the values that it shows. [fields] is a name or a pattern, as Grafana writes it. */
@Serializable
public data class ReduceOptions(
    val calculation: Calculation,
    val isShowingAllValues: Boolean,
    val limit: Int?,
    val fields: String?,
) {
    public enum class Calculation { LAST_NOT_NULL, LAST, MEAN, MIN, MAX, SUM }
}
