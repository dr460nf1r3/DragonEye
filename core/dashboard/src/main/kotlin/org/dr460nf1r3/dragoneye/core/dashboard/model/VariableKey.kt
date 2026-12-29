package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** One variable of a dashboard. The [section] is null for a variable that counts in the whole dashboard. */
@Serializable
public data class VariableKey(
    val name: String,
    val section: SectionKey? = null,
)
