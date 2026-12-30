package org.dr460nf1r3.dragoneye.data.loki

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray

/** One message of a live tail. */
@Serializable
internal data class WireTail(
    /** Each element is a [WireResult.Stream]. */
    val streams: JsonArray = JsonArray(emptyList()),
    /** Null when Loki dropped nothing. */
    @SerialName("dropped_entries")
    val dropped: List<Entry>? = null,
) {
    /** A line that Loki did not send. */
    @Serializable
    data class Entry(
        val timestamp: String,
    )
}
