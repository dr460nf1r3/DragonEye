package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/**
 * A link of a panel or of each value of a field, as its author wrote it. Its texts can have variables in them, and also
 * references to the value and to its row, such as `${__value.raw}`. The [url] comes from a server, so nothing can open
 * it without a check of its scheme. An address without a server starts from the [base]. The [values] of the dashboard
 * stay apart from the texts, so nothing reads a value as a reference.
 */
@Serializable
public data class DataLink(
    val title: String,
    val url: String,
    val base: LinkBase? = null,
    val values: LinkValues = LinkValues(),
)
