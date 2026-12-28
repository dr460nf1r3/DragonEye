package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

@Serializable
public data object AlertListContent : PanelContent.Listing, PanelContent.Tile {
    override val typeName: String get() = "alertlist"
    override val hasResult: Boolean get() = false
}
