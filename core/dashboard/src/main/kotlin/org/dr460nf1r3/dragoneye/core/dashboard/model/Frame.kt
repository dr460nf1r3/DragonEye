package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** One table of a result. All columns have the same length. A time series is a time column and a number column. */
@Serializable
public data class Frame(
    val refId: String,
    val name: String?,
    val fields: List<Field>,
)
