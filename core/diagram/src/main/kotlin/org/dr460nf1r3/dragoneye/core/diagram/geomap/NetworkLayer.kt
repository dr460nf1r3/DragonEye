package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.ui.geometry.Offset
import org.dr460nf1r3.dragoneye.core.chart.mark.ShownFrame
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapFigure
import org.dr460nf1r3.dragoneye.core.diagram.card.uniqueIds
import org.dr460nf1r3.dragoneye.core.diagram.dimension.find
import org.dr460nf1r3.dragoneye.core.diagram.dimension.plainAt
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneArea
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneItem

private const val ARROW = 3f
private const val MOST_EDGES = 20_000

/**
 * A marker for each node, and the edges between them.
 * Ported from public/app/plugins/panel/geomap/layers/data/networkLayer.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal class NetworkLayer(
    private val index: Int,
    private val figure: MapFigure.Network,
    private val nodes: ShownFrame,
    private val edges: ShownFrame,
    private val texts: LayerTexts,
) {
    private val values = StyleValues(figure.nodes, nodes)

    fun draw(
        name: String,
        placed: PlacedRows,
        look: MapMark.Look,
    ): DrawnLayer {
        val ids = nodes.find("id")
        val ends =
            placed.rows.associate { (row, point) -> ids.plainAt(row) to End(point.onPlane(), values.sizeAt(row)) }
        val lines = edgesBetween(ends)
        val edgeIds = uniqueIds(lines.map { it.second.title })
        val edgeItems = lines.mapIndexed { place, (_, item) -> item.copy(id = "$index:edge:${edgeIds[place]}") }
        return DrawnLayer(
            name = name,
            parts = listOf(MapPart.Tracks(lines.map { it.first }), MapPart.Marks(placed.marks(values, look))),
            items = edgeItems + placed.items(values::sizeAt),
            places = placed.places,
            legend = if (figure.hasLegend) values.legend(name) else emptyList(),
            description = texts.describe(name, placed, values.measured),
            notice = texts.missing(name, placed),
        )
    }

    private fun edgesBetween(places: Map<String, End>): List<Pair<MapTrack, PlaneItem>> {
        val style = StyleValues(figure.edges, edges)
        val ends = listOf("source", "target").map(edges::find)
        val count = ends.first()?.run { field.column.size } ?: 0
        val edges =
            (0 until count).asSequence().mapNotNull { row ->
                val names = ends.map { it.plainAt(row) }
                val line = names.mapNotNull(places::get)
                if (line.size == ends.size) trackOf(row, line, style) to itemOf(row, names, line) else null
            }
        return edges.take(MOST_EDGES).toList()
    }

    private fun trackOf(
        row: Int,
        line: List<End>,
        style: StyleValues,
    ) = MapTrack(
        stops =
            line.map { end ->
                MapTrack.Stop(at = end.at, color = style.colorAt(row), width = style.sizeAt(row), gap = end.radius)
            },
        arrow = figure.arrow,
        arrowLength = ARROW,
        text = style.textAt(row),
        label = figure.edges.label,
    )

    private fun itemOf(
        row: Int,
        names: List<String>,
        line: List<End>,
    ) = PlaneItem(
        id = "",
        title = texts.edge(names),
        facts = LateFacts(edges.fields, row),
        area = PlaneArea.Line(line.map { it.at }),
    )

    private data class End(
        val at: Offset,
        val radius: Float,
    )
}
