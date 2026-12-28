package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Align

/** How a layer of a map draws a place or a line. The sizes are pixels. */
@Serializable
public data class MapStyle(
    val color: Dimension.Color = Dimension.Color("dark-green"),
    val size: Dimension.Scale = Dimension.Scale(fixed = 5f, min = 2f, max = 15f),
    val opacity: Float = 0.4f,
    val lineWidth: Float = 1f,
    /** The path of an icon. */
    val symbol: Dimension.Text = Dimension.Text("img/icons/marker/circle.svg"),
    /** The side of the place where the symbol is. */
    val horizontal: Align = Align.CENTER,
    val vertical: Align = Align.CENTER,
    val rotation: Dimension.Angle = Dimension.Angle(),
    val label: Label? = null,
) {
    /** A text with the place at its [horizontal] and [vertical] part, moved by [right] and [down]. */
    @Serializable
    public data class Label(
        val text: Dimension.Text,
        val size: Float = 12f,
        val horizontal: Align = Align.CENTER,
        val vertical: Align = Align.CENTER,
        val right: Float = 0f,
        val down: Float = 0f,
    )
}
