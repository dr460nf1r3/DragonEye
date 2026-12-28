package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** How a time series panel or a state timeline draws one series. See [FieldOptions] for null. */
@Serializable
public data class GraphStyle(
    val drawing: Drawing? = null,
    val interpolation: Interpolation? = null,
    val lineWidth: Int? = null,
    val fillOpacity: Int? = null,
    val points: Points? = null,
    val gaps: Gaps? = null,
    val stacking: Stacking? = null,
    val axis: Axis? = null,
    val thresholds: ThresholdStyle? = null,
    val transform: Transform? = null,
    /** A longer distance between two samples is a gap. Zero means the distance that the data source gives. */
    val longestStepMilliseconds: Long? = null,
) {
    public enum class Drawing { LINE, BARS, POINTS }

    public enum class Interpolation { LINEAR, SMOOTH, STEP_BEFORE, STEP_AFTER }

    public enum class Points { AUTO, ALWAYS, NEVER }

    /** Changes the values before the panel draws them. The legend has the values without the change. */
    public enum class Transform { NONE, CONSTANT, NEGATIVE_Y }

    public enum class ThresholdStyle { OFF, LINE, AREA, LINE_AND_AREA }

    /** Whether a line goes on over a missing value. */
    @Serializable
    public sealed interface Gaps {
        @Serializable
        public data object Open : Gaps

        @Serializable
        public data object Connected : Gaps

        @Serializable
        public data class ConnectedBelow(
            val milliseconds: Long,
        ) : Gaps
    }

    @Serializable
    public data class Stacking(
        val mode: Mode,
        val group: String?,
    ) {
        public enum class Mode { NONE, NORMAL, PERCENT }
    }

    @Serializable
    public data class Axis(
        val placement: Placement? = null,
        val label: String? = null,
        val softMin: Double? = null,
        val softMax: Double? = null,
        val scale: Scale? = null,
        /** The zero line is in the middle of the axis. */
        val hasCenteredZero: Boolean? = null,
    ) {
        public enum class Placement { AUTO, LEFT, RIGHT, HIDDEN }

        @Serializable
        public sealed interface Scale {
            @Serializable
            public data object Linear : Scale

            @Serializable
            public data class Logarithmic(
                val base: Int,
            ) : Scale

            /** Linear from zero to [linearThreshold] and logarithmic above it, for both signs. */
            @Serializable
            public data class SymmetricLogarithmic(
                val base: Int,
                val linearThreshold: Double,
            ) : Scale
        }
    }
}
