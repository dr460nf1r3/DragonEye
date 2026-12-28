package org.dr460nf1r3.dragoneye.data.loki

import kotlinx.serialization.Serializable

/** The names of labels or the values of a label. Loki leaves out [data] when there are none. */
@Serializable
internal data class WireNames(
    val status: String,
    val data: List<String> = emptyList(),
)
