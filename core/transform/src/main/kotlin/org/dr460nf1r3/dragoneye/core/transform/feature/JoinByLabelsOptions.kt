package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.Serializable

@Serializable
internal data class JoinByLabelsOptions(
    /** The label whose values are the names of the new columns. */
    val value: String? = null,
    val join: List<String>? = null,
    val refId: String? = null,
)
