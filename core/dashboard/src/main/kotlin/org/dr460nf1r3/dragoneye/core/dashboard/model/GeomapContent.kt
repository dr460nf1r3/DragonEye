package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The [layers] in the order in which they are drawn. A [baseMap] is null for the default one of Grafana. */
@Serializable
public data class GeomapContent(
    val layers: List<MapLayer> = emptyList(),
    val view: MapView = MapView.Place(),
    val baseMap: String? = null,
) : PanelContent.Diagram
