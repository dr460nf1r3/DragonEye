package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * What an empty cell of a new column gets.
 * Ported from packages/grafana-data/src/types/transformations.ts and
 * packages/grafana-data/src/transformations/transformers/utils.ts of Grafana 13.4.0 (Apache-2.0).
 */
@Serializable
internal enum class SpecialValue(
    val text: String?,
) {
    @SerialName("true")
    TRUE("true"),

    @SerialName("false")
    FALSE("false"),

    @SerialName("null")
    NULL(null),

    @SerialName("empty")
    EMPTY(""),

    @SerialName("zero")
    ZERO("0"),
}
