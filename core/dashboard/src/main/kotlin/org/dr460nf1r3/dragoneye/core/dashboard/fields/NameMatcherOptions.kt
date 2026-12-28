package org.dr460nf1r3.dragoneye.core.dashboard.fields

import kotlinx.serialization.Serializable

@Serializable
internal data class NameMatcherOptions(
    val mode: String? = null,
    val names: Set<String>? = null,
    val pattern: String? = null,
)
