package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

@Serializable
public data object NodeGraphContent : PanelContent.Diagram, PanelContent.Tile {
    override val typeName: String get() = "nodeGraph"
}
