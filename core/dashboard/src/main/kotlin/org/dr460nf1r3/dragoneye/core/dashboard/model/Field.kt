package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** One column of a [Frame]. The [displayName] is the legend that the data source made. */
@Serializable
public data class Field(
    val name: String,
    val labels: Map<String, String>,
    val displayName: String?,
    val column: Column,
)
