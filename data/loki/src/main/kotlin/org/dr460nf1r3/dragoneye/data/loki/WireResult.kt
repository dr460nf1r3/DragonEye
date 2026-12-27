package org.dr460nf1r3.dragoneye.data.loki

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray

/** The answer to a query. */
@Serializable
internal data class WireResult(
    val data: Data,
) {
    @Serializable
    data class Data(
        val resultType: String,
        /** The elements are a [Stream] only if the query gives lines. */
        val result: JsonArray,
    )

    /** Each value is an array of the time in nanoseconds, the text and the [Labels], which can be absent. */
    @Serializable
    data class Stream(
        val stream: Map<String, String>,
        val values: List<JsonArray>,
    )

    @Serializable
    data class Labels(
        val structuredMetadata: Map<String, String> = emptyMap(),
        val parsed: Map<String, String> = emptyMap(),
    )
}
