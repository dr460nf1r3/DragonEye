package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** What a map shows first. At a zoom of 0, the world has 256 pixels, and each step doubles them. */
@Serializable
public sealed interface MapView {
    @Serializable
    public data class Place(
        val longitude: Double = 0.0,
        val latitude: Double = 0.0,
        val zoom: Double = 1.0,
    ) : MapView

    /** The data of the [layer], or of all layers without a name. The [padding] is a share of the panel in percent. */
    @Serializable
    public data class Data(
        val layer: String? = null,
        val isLastOnly: Boolean = false,
        val maxZoom: Double? = null,
        val padding: Float = 5f,
    ) : MapView
}
