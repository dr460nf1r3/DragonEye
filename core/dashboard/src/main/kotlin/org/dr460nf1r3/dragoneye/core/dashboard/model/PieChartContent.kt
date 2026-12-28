package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** Shares of a whole. The [labels] are the texts inside the slices. */
@Serializable
public data class PieChartContent(
    val reduce: ReduceOptions,
    val isDonut: Boolean = false,
    val order: Order = Order.DESCENDING,
    val labels: Set<Part> = emptySet(),
    val legend: Legend = Legend(),
) : PanelContent.Plot {
    /** The order of the slices by their values. */
    public enum class Order { DESCENDING, ASCENDING, NONE }

    /** What a text says about a slice. */
    public enum class Part { NAME, VALUE, PERCENT }

    /** The [limit] is the number of rows, and null means all of them. */
    @Serializable
    public data class Legend(
        val isVisible: Boolean = true,
        val parts: Set<Part> = setOf(Part.PERCENT),
        val limit: Int? = null,
    )
}
