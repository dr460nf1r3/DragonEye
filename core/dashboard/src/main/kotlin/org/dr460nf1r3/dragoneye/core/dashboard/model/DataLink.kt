package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** A link of a panel or of a field, as its author wrote it. Its texts can have variables in them. */
@Serializable
public data class DataLink(
    val title: String,
    val url: String,
)
