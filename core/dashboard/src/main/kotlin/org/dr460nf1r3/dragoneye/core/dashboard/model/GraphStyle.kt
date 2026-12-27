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
) {
    public enum class Drawing { LINE, BARS, POINTS }

    public enum class Interpolation { LINEAR, SMOOTH, STEP_BEFORE, STEP_AFTER }

    public enum class Points { AUTO, ALWAYS, NEVER }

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
        val logarithmBase: Int? = null,
    ) {
        public enum class Placement { AUTO, LEFT, RIGHT, HIDDEN }
    }
}
