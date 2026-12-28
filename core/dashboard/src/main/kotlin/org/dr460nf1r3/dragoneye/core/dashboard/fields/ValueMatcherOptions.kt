package org.dr460nf1r3.dragoneye.core.dashboard.fields

import kotlinx.serialization.Serializable

@Serializable
internal data class ValueMatcherOptions(
    val reducer: String,
    val op: String? = null,
    val value: Double? = null,
)
