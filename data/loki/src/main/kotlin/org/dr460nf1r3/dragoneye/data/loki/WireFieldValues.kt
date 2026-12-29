package org.dr460nf1r3.dragoneye.data.loki

import kotlinx.serialization.Serializable

/** The answer of `detected_field/<name>/values`. */
@Serializable
internal data class WireFieldValues(
    val values: List<String> = emptyList(),
)
