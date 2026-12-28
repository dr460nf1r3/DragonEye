package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** One layer of a map. The [query] is the ID of the only one that it shows, or null for all queries. */
@Serializable
public data class MapLayer(
    val name: String,
    val figure: MapFigure,
    val location: MapLocation = MapLocation.Automatic(),
    val query: String? = null,
    val opacity: Float = 1f,
)
