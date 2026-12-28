package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

@Serializable
public data object CandlestickContent : PanelContent.Plot, PanelContent.Tile {
    override val typeName: String get() = "candlestick"
}
