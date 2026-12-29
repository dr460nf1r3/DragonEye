package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Placement
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale

private const val DEFAULT_STEPS = 64
private const val DEFAULT_EXPONENT = 0.5
private const val SMALLEST_COUNT = 1e-9

/** How many values are in each bucket over time. Without a [calculation], the data source has counted them. */
@Serializable
public data class HeatmapContent(
    val calculation: Calculation? = null,
    val rows: Rows = Rows(),
    val axis: Axis = Axis(),
    val colors: Colors = Colors(),
    val shown: Shown = Shown(),
    val cellGap: Int = 1,
    val hasLegend: Boolean = true,
) : PanelContent.Plot {
    /** The buckets that Grafana makes from the values of the series. */
    @Serializable
    public data class Calculation(
        val time: Buckets = Buckets(),
        val values: Buckets = Buckets(),
        val scale: Scale = Scale.Linear,
    )

    /** The [value] is a size or a number of buckets. The size of a time can be a duration. */
    @Serializable
    public data class Buckets(
        val value: String? = null,
        val isCount: Boolean = false,
    )

    /** How a frame is read that has one field for each bucket. */
    @Serializable
    public data class Rows(
        val side: Side = Side.AUTO,
        /** Without a scale, each bucket has the same height. */
        val scale: Scale? = null,
        val valueName: String? = null,
    )

    /** Which part of a bucket its name gives. */
    public enum class Side { AUTO, UPPER, LOWER, MIDDLE }

    @Serializable
    public data class Axis(
        val unit: String? = null,
        val decimals: Int? = null,
        val min: Double? = null,
        val max: Double? = null,
        val isReversed: Boolean = false,
        val placement: Placement = Placement.AUTO,
    )

    @Serializable
    public data class Colors(
        val scheme: String = "Oranges",
        /** A colour that becomes more opaque with the count, instead of the [scheme]. */
        val fill: String? = null,
        /** Null for an opacity that grows evenly with the count. */
        val exponent: Double? = DEFAULT_EXPONENT,
        val steps: Int = DEFAULT_STEPS,
        val min: Double? = null,
        val max: Double? = null,
        val isReversed: Boolean = false,
    )

    /** Only the counts between these two limits have a cell. */
    @Serializable
    public data class Shown(
        val above: Double? = SMALLEST_COUNT,
        val below: Double? = null,
        val unit: String? = null,
        val decimals: Int? = null,
    )
}
