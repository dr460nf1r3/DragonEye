package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** How an XY chart draws the points of one series and the line between them. See [FieldOptions] for null. */
@Serializable
public data class PointStyle(
    val marks: Marks? = null,
    val shape: Shape? = null,
    val diameter: Double? = null,
    /** The diameter for the lowest value of a field that gives the sizes, and [largest] is the one for the highest. */
    val smallest: Double? = null,
    val largest: Double? = null,
    val outlineWidth: Double? = null,
    val line: Line? = null,
) {
    public enum class Marks { POINTS, LINES, POINTS_AND_LINES }

    public enum class Shape { CIRCLE, SQUARE }

    /** The lengths of the [dashes] and of the gaps between them, by turns. A solid line has none. */
    @Serializable
    public data class Line(
        val dashes: List<Double>,
        val isDotted: Boolean = false,
    )
}
