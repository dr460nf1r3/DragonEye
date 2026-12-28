package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive

/** The options of all value filters. A filter reads only its own. */
@Serializable
internal data class ValueFilterOptions(
    val value: JsonPrimitive? = null,
    val from: JsonPrimitive? = null,
    val to: JsonPrimitive? = null,
    @SerialName("inclusive")
    val isInclusive: Boolean = false,
    @SerialName("allowOpenBounds")
    val isOpenAllowed: Boolean = false,
    @SerialName("includeMissing")
    val isMissingIncluded: Boolean? = null,
    val values: List<JsonPrimitive> = emptyList(),
    val mode: String? = null,
)
