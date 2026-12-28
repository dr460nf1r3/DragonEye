package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

@Serializable
public data class CanvasElement(
    val name: String,
    val figure: CanvasFigure,
    val place: CanvasPlace = CanvasPlace(),
    val background: Dimension.Color? = null,
    val image: Image? = null,
    val border: Border = Border(),
    val connections: List<CanvasConnection> = emptyList(),
) {
    /** The [source] is a path on the server of Grafana, or the address of an image elsewhere. */
    @Serializable
    public data class Image(
        val source: Dimension.Text,
        val fit: Fit = Fit.CONTAIN,
    ) {
        public enum class Fit { CONTAIN, COVER, ORIGINAL, TILE, FILL }
    }

    @Serializable
    public data class Border(
        val color: Dimension.Color? = null,
        val width: Float = 0f,
        val radius: Float = 0f,
    )
}
