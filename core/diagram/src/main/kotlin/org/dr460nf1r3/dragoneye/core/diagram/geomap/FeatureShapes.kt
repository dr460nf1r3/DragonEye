package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.geo.GeoFeature
import org.dr460nf1r3.dragoneye.core.dashboard.geo.GeoPoint
import org.dr460nf1r3.dragoneye.core.dashboard.geo.GeoShape
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Comparison
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapStyle
import org.dr460nf1r3.dragoneye.core.diagram.dimension.FARTHEST
import org.dr460nf1r3.dragoneye.core.diagram.dimension.markOf
import org.dr460nf1r3.dragoneye.core.diagram.plane.boundsOf
import org.dr460nf1r3.dragoneye.core.diagram.plane.pathOf

/** The areas and lines of the features, or null for points. A feature can have its own colours. */
internal fun GeoFeature.shapeWith(style: MapStyle): MapShape? {
    val (lines, color) =
        when (val shape = shape) {
            is GeoShape.Areas -> shape.areas.flatten() to "fill"
            is GeoShape.Lines -> shape.lines to "stroke"
            is GeoShape.Points -> emptyList<List<GeoPoint>>() to ""
        }
    val points = lines.filter { it.size > 1 }.map { line -> line.map(GeoPoint::onPlane) }
    if (points.isEmpty()) return null
    return MapShape(
        path = ringsOf(points),
        bounds = boundsOf(points.flatten()),
        isArea = shape is GeoShape.Areas,
        color = colorOf(color, style),
        opacity = (numberOf("fill-opacity") ?: style.opacity).coerceIn(minimumValue = 0f, maximumValue = 1f),
        lineWidth = (numberOf("stroke-width") ?: style.lineWidth).coerceAtLeast(0f),
    )
}

/** The markers of a feature that is points. */
internal fun GeoFeature.marksWith(
    style: MapStyle,
    look: MapMark.Look,
): List<MapMark> =
    (shape as? GeoShape.Points)?.points.orEmpty().map { point ->
        MapMark(
            at = point.onPlane(),
            radius = (numberOf("marker-size") ?: style.size.fixed).coerceAtLeast(0f),
            color = colorOf("marker-color", style),
            look = look,
            rotation = style.rotation.fixed,
            text = style.label?.run { textOf(text) }.orEmpty(),
        )
    }

private fun GeoFeature.textOf(source: Dimension.Text): String? =
    source.field.let { field -> if (field == null) source.fixed else valueOf(field).plainText() }

private fun GeoFeature.valueOf(name: String): CellValue = properties[name] ?: CellValue.Missing

private fun GeoFeature.numberOf(name: String): Float? =
    valueOf(name)
        .plainText()
        ?.toFloatOrNull()
        ?.takeIf { it.isFinite() }
        ?.coerceAtMost(FARTHEST)

private fun GeoFeature.colorOf(
    name: String,
    style: MapStyle,
): MarkColor? = markOf(valueOf(name).plainText() ?: style.color.fixed)

// The rule for even numbers makes the inner rings of an area holes, without a look at their direction.
private fun ringsOf(lines: List<List<Offset>>): Path =
    Path().apply {
        fillType = PathFillType.EvenOdd
        lines.forEach { line ->
            addPath(pathOf(line))
        }
    }

/**
 * Ported from public/app/plugins/panel/geomap/utils/checkFeatureMatchesStyleRule.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun MapFigure.Rule.fits(feature: GeoFeature): Boolean =
    comparison.isTrue(left = feature.properties[property]?.plainText() ?: "null", right = value)

/**
 * Numbers have the order of numbers, and other texts have the one of the alphabet. Ported from
 * packages/grafana-data/src/transformations/matchers/compareValues.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun Comparison.isTrue(
    left: String,
    right: String,
): Boolean {
    val (first, second) = left.toDoubleOrNull() to right.toDoubleOrNull()
    val order = if (first == null || second == null) left.compareTo(right) else first.compareTo(second)
    return when (this) {
        Comparison.EQUAL -> left == right
        Comparison.NOT_EQUAL -> left != right
        Comparison.GREATER -> order > 0
        Comparison.GREATER_OR_EQUAL -> order >= 0
        Comparison.LOWER -> order < 0
        Comparison.LOWER_OR_EQUAL -> order <= 0
    }
}
