package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The place of an element in its panel. The [rotation] is in degrees. */
@Serializable
public data class CanvasPlace(
    val horizontal: Side = Side(),
    val vertical: Side = Side(),
    val rotation: Float = 0f,
) {
    /** In pixels, or in percent for [Anchor.SCALE]. An element between two edges does not use its [length]. */
    @Serializable
    public data class Side(
        val anchor: Anchor = Anchor.START,
        val start: Float = 0f,
        val end: Float = 0f,
        val length: Float = 100f,
    )

    public enum class Anchor { START, CENTER, END, BOTH, SCALE }
}
