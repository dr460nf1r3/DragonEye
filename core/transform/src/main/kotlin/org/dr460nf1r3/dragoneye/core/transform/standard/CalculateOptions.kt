package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * The options of `calculateField`, with one object for each mode.
 * Ported from packages/grafana-data/src/transformations/transformers/calculateField.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
@Serializable
internal data class CalculateOptions(
    val mode: String = REDUCE_ROW,
    /** With false, the frames are not joined, and the time does not stay when the result replaces the fields. */
    @SerialName("timeSeries") val isTimeSeries: Boolean = true,
    val reduce: Row? = null,
    val window: Window? = null,
    val cumulative: Cumulative? = null,
    val binary: Binary? = null,
    val unary: Unary? = null,
    val index: Index? = null,
    val template: Template? = null,
    @SerialName("replaceFields") val isReplacing: Boolean = false,
    val alias: String? = null,
) {
    @Serializable
    data class Row(
        val include: Set<String> = emptySet(),
        val reducer: String = SUM,
        val nullValueMode: String? = null,
    )

    @Serializable
    data class Cumulative(
        val field: String = "",
        val reducer: String = SUM,
    )

    @Serializable
    data class Window(
        val field: String = "",
        val reducer: String = MEAN,
        val windowSize: Double = 0.1,
        val windowSizeMode: String = PERCENTAGE,
        val windowAlignment: String = "trailing",
    )

    @Serializable
    data class Unary(
        val operator: String = "abs",
        val fieldName: String = "",
    )

    /** An old dashboard has a text for a side, which is the name of a field or a number. */
    @Serializable
    data class Binary(
        val left: JsonElement? = null,
        val operator: String = "+",
        val right: JsonElement? = null,
    )

    @Serializable
    data class Index(
        @SerialName("asPercentile") val isShare: Boolean = false,
    )

    @Serializable
    data class Template(
        val template: String = "",
        val decimals: Int? = null,
    )

    companion object {
        const val REDUCE_ROW: String = "reduceRow"
        const val CUMULATIVE: String = "cumulativeFunctions"
        const val WINDOW: String = "windowFunctions"
        const val BINARY: String = "binary"
        const val UNARY: String = "unary"
        const val INDEX: String = "index"
        const val TEMPLATE: String = "template"

        const val SUM: String = "sum"
        const val MEAN: String = "mean"
        const val PERCENTAGE: String = "percentage"
    }
}
