package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.diagram.dimension.plainAt

private const val THICKEST = 100f
private const val SHORTEST_DASH = 0.1f
private val DASH_SEPARATOR = Regex("""[ \t\r\n,]+""")

/** Ported from public/app/plugins/panel/nodeGraph/utils.ts of Grafana 13.4.0 (AGPL-3.0-only). */
internal fun GraphFields.edges(
    rows: List<Int>,
    units: NodeGraphContent.Units,
): List<Graph.Edge> =
    rows.map { row ->
        val values = main.statAt(row, units.main) to secondary.statAt(row, units.secondary)
        Graph.Edge(
            id = named(ID).plainAt(row),
            source = named(SOURCE).plainAt(row),
            target = named(TARGET).plainAt(row),
            main = values.first,
            secondary = values.second,
            isHighlighted = named("highlighted").isTrueAt(row),
            thickness = named("thickness").sizeAt(row, THICKEST) ?: 1f,
            color = named("color").colorNamedAt(row),
            dashes = dashesOf(named("strokedasharray").plainAt(row)),
            facts = factsAt(row, values),
        )
    }

// A list with a mistake draws a full line, as in a browser.
private fun dashesOf(text: String): List<Float> {
    val lengths = text.trim().split(DASH_SEPARATOR).map { it.toFloatOrNull() ?: Float.NaN }
    return when {
        lengths.any { !it.isFinite() || it < 0 } || lengths.sum() < SHORTEST_DASH -> emptyList()
        lengths.size % 2 == 1 -> lengths + lengths
        else -> lengths
    }
}
