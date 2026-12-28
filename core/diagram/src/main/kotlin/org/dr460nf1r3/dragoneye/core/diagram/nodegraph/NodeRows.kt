package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import androidx.compose.ui.geometry.Offset
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.chart.mark.ShownField
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.diagram.dimension.lengthAt
import org.dr460nf1r3.dragoneye.core.diagram.dimension.numberAt
import org.dr460nf1r3.dragoneye.core.diagram.dimension.plainAt

private const val LARGEST_NODE = 1_000f

/** Ported from public/app/plugins/panel/nodeGraph/utils.ts of Grafana 13.4.0 (AGPL-3.0-only). */
internal fun GraphFields.nodeAt(
    row: Int,
    arcs: List<ArcField>,
    units: NodeGraphContent.Units,
): Graph.Node {
    val values = main.statAt(row, units.main) to secondary.statAt(row, units.secondary)
    val color = named("color")
    return Graph.Node(
        id = named(ID).plainAt(row),
        title = named("title").plainAt(row),
        subtitle = named("subtitle").plainAt(row),
        main = values.first,
        secondary = values.second,
        arcs = arcsAt(row, arcs),
        color = if (color == null || color.options.color == null) color.colorNamedAt(row) else color.colorAt(row),
        icon = named("icon").plainAt(row),
        radius = named("noderadius").sizeAt(row, LARGEST_NODE) ?: NODE_RADIUS,
        isHighlighted = named("highlighted").isTrueAt(row),
        place = placeAt(row),
        facts = factsAt(row, values, arcs.map(ArcField::field)),
    )
}

internal fun ShownField?.colorNamedAt(row: Int) = plainAt(row).takeIf { it.isNotEmpty() }?.let(MarkColor::named)

// An arc never goes further than the full circle. One with the full share is alone.
private fun arcsAt(
    row: Int,
    arcs: List<ArcField>,
): List<Graph.Arc> {
    val sections = arcs.map { Graph.Arc(it.color, (it.field.numberAt(row) ?: 0.0).toFloat()) }.filter { it.share > 0 }
    val full = sections.firstOrNull { it.share >= 1 }
    if (full != null) return listOf(full.copy(share = 1f))
    var rest = 1f
    return sections.mapNotNull { arc ->
        val share = arc.share.coerceAtMost(rest)
        rest -= share
        if (share > 0) arc.copy(share = share) else null
    }
}

private fun GraphFields.placeAt(row: Int): Offset? {
    val x = named("fixedx").lengthAt(row)
    val y = named("fixedy").lengthAt(row)
    return if (x == null || y == null) null else Offset(x = x, y = y)
}

/** Null for a number that cannot be a size. */
internal fun ShownField?.sizeAt(
    row: Int,
    largest: Float,
): Float? = lengthAt(row)?.takeIf { it > 0 }?.coerceAtMost(largest)
