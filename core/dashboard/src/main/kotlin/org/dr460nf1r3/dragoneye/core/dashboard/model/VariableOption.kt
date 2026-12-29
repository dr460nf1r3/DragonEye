package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

@Serializable
public data class VariableOption(
    val text: String,
    val value: String,
    /** What `${name.path}` gives, by the path. */
    val fields: Map<String, String> = emptyMap(),
)
