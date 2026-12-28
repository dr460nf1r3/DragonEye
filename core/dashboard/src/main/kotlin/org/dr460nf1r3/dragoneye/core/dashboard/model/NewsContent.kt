package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The entries of a feed. The [address] is empty if the author cleared it. */
@Serializable
public data class NewsContent(
    val address: String,
) : PanelContent.Listing {
    override val hasResult: Boolean get() = false
}
