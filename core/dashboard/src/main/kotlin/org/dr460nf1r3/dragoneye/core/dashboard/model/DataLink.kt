package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/**
 * A link of each value of a field. The [url] can have references to the value and to its row, such as
 * `${__value.raw}`, and it comes from a server, so nothing can open it without a check of its scheme.
 */
@Serializable
public data class DataLink(
    val title: String,
    val url: String,
)
