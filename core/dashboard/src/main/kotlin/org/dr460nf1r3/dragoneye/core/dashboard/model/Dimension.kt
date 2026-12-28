package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

private const val FULL_TURN = 360f

/** What an element of a canvas or a marker of a map depends on: a value of the options, or a field of the data. */
@Serializable
public sealed interface Dimension {
    /** The name of the field in the data. Null without one. */
    public val field: String?

    @Serializable
    public data class Color(
        val fixed: String,
        override val field: String? = null,
    ) : Dimension

    /** The smallest value of the field has the size [min], and the largest one has [max]. */
    @Serializable
    public data class Scale(
        val fixed: Float,
        val min: Float = fixed,
        val max: Float = fixed,
        override val field: String? = null,
    ) : Dimension

    @Serializable
    public data class Text(
        val fixed: String,
        override val field: String? = null,
    ) : Dimension

    /** An angle in degrees. A value of the field that is not between [min] and [max] starts again or stops there. */
    @Serializable
    public data class Angle(
        val fixed: Float = 0f,
        val min: Float = -FULL_TURN,
        val max: Float = FULL_TURN,
        val isClamped: Boolean = false,
        override val field: String? = null,
    ) : Dimension
}
