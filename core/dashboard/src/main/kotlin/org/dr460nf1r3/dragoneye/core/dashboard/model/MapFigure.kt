package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Arrow
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Comparison

/** What a layer of a map draws. */
@Serializable
public sealed interface MapFigure {
    @Serializable
    public data class Markers(
        val style: MapStyle = MapStyle(),
        val hasLegend: Boolean = true,
    ) : MapFigure

    /** A line through the places of all rows. */
    @Serializable
    public data class Route(
        val style: MapStyle = MapStyle(),
        val arrow: Arrow = Arrow.NONE,
    ) : MapFigure

    @Serializable
    public data class Network(
        val nodes: MapStyle = MapStyle(),
        val edges: MapStyle = MapStyle(),
        val arrow: Arrow = Arrow.NONE,
        val hasLegend: Boolean = false,
    ) : MapFigure

    /** The [radius] of a row and its [blur] are pixels. */
    @Serializable
    public data class Heat(
        val weight: Dimension.Scale,
        val radius: Float,
        val blur: Float,
    ) : MapFigure

    @Serializable
    public data object LastPoint : MapFigure

    /** The features of a file. The first of the [rules] that fits a feature has its style. */
    @Serializable
    public data class Shapes(
        val address: String,
        val style: MapStyle = MapStyle(),
        val rules: List<Rule> = emptyList(),
    ) : MapFigure

    @Serializable
    public data class Rule(
        val property: String,
        val comparison: Comparison,
        val value: String,
        val style: MapStyle,
    )

    @Serializable
    public data class Other(
        val typeName: String,
    ) : MapFigure
}
