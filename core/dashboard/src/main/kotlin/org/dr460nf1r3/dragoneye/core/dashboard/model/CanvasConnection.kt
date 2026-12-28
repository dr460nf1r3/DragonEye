package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** A line from an element to the one with the name [target], or to a place in the panel if [target] is null. */
@Serializable
public data class CanvasConnection(
    val from: Point,
    val to: Point,
    val target: String? = null,
    val color: Dimension.Color? = null,
    val width: Dimension.Scale? = null,
    val radius: Dimension.Scale? = null,
    val direction: Direction = Direction(),
    val style: Style = Style.SOLID,
    /** Shares of the way between the ends that the line had when the user made the corners. */
    val corners: List<Point> = emptyList(),
    val firstFrom: Point? = null,
    val firstTo: Point? = null,
) {
    /** On an element, the middle is 0, the right and the upper edge are 1. */
    @Serializable
    public data class Point(
        val x: Float,
        val y: Float,
    )

    /** A positive value of the [field] is a line forward, and a negative one is a line back. */
    @Serializable
    public data class Direction(
        val fixed: Arrow = Arrow.FORWARD,
        val field: String? = null,
    )

    public enum class Arrow { NONE, FORWARD, REVERSE, BOTH }

    public enum class Style { SOLID, DASHED, DOTTED }
}
