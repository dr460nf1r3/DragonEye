package org.dr460nf1r3.dragoneye.core.diagram.geomap

import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkName
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Arrow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Comparison
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GeomapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapLayer
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapStyle
import org.dr460nf1r3.dragoneye.core.diagram.SampleFiles
import org.dr460nf1r3.dragoneye.core.diagram.dataOf
import org.dr460nf1r3.dragoneye.core.diagram.drawingOf
import org.dr460nf1r3.dragoneye.core.diagram.fieldOf
import org.dr460nf1r3.dragoneye.core.diagram.panelOf
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneArea
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneFact
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val AREAS = "maps/areas.geojson"

/**
 * Some cases are ported from public/app/plugins/panel/geomap/layers/data/networkLayer.test.tsx and
 * public/app/plugins/panel/geomap/utils/checkFeatureMatchesStyleRule.test.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
@RunWith(RobolectricTestRunner::class)
class MapLayersTest {
    private val requests = mutableListOf<String>()
    private val nodes =
        Frame(
            refId = "A",
            name = "nodes",
            fields =
                listOf(
                    fieldOf("id", listOf("a", "b", "c")),
                    fieldOf("lat", 0, 10, 20),
                    fieldOf("lon", 0, 20, 40),
                ),
        )
    private val edges =
        Frame(
            refId = "B",
            name = "edges",
            fields =
                listOf(
                    fieldOf("id", listOf("ab", "bc", "cx")),
                    fieldOf("source", listOf("a", "b", "c")),
                    fieldOf("target", listOf("b", "c", "x")),
                    fieldOf("load", 1, 3, 9),
                ),
        )

    @Test
    fun `a network has a marker for each node and a line for each edge between two of them`() {
        val width = Dimension.Scale(fixed = 5f, min = 1f, max = 9f, field = "load")
        val figure = MapFigure.Network(edges = MapStyle(size = width), arrow = Arrow.BOTH)

        val scene = drawing(MapLayer("Net", figure), nodes, edges).scene as MapScene

        val (tracks, marks) = scene.parts
        val places = (marks as MapPart.Marks).marks.map { it.at }
        assertEquals(3, places.size)
        assertEquals(
            listOf(places.take(2), places.drop(1)),
            (tracks as MapPart.Tracks).tracks.map { track -> track.stops.map { it.at } },
        )
        assertEquals(listOf(1f, 3f), tracks.tracks.map { it.stops.first().width })
        assertEquals(listOf("From a to b", "From b to c", "a", "b", "c"), scene.items.map { it.title })
        assertEquals(PlaneFact(name = "edges load", value = "3"), scene.items[1].facts.last())
        assertEquals(PlaneArea.Line(places.take(2)), scene.items.first().area)
    }

    @Test
    fun `a network without edges is empty, as in Grafana`() {
        val drawing = drawing(MapLayer("Net", MapFigure.Network()), nodes)

        assertEquals(0, drawing.scene.items.size)
        assertEquals(emptyList<MarkName>(), drawing.legend)
        assertEquals(listOf("Net: no field has a place"), drawing.notices)
    }

    @Test
    fun `a network only has a legend if the options ask for it`() {
        val style = MapStyle(color = Dimension.Color("red"))
        val legends =
            listOf(true, false).map { hasLegend ->
                val figure = MapFigure.Network(nodes = style, hasLegend = hasLegend)
                drawing(MapLayer("Net", figure), nodes, edges).legend
            }

        assertEquals(listOf(listOf(MarkName("Net", MarkColor.named("red"))), emptyList()), legends)
    }

    @Test
    fun `an area has the style of the first rule that fits`() {
        val rules =
            listOf(
                ruleOf(property = "people", comparison = Comparison.GREATER, value = "10", color = "red"),
                ruleOf(property = "name", comparison = Comparison.EQUAL, value = "Small", color = "blue"),
                ruleOf(property = "name", comparison = Comparison.NOT_EQUAL, value = "Big", color = "green"),
            )

        assertEquals(listOf("red", "blue"), colorsWith(rules))
        assertEquals(listOf("purple", "blue"), colorsWith(rules.drop(1)))
        assertEquals(listOf("purple", "green"), colorsWith(rules.drop(2)))
    }

    @Test
    fun `a rule compares numbers and texts as Grafana does`() {
        fun fits(
            property: String,
            comparison: Comparison,
            value: String,
        ) = colorsWith(listOf(ruleOf(property = property, comparison = comparison, value = value, color = "red"))) ==
            listOf("purple", "red")

        assertEquals(true, fits("people", Comparison.EQUAL, "3"))
        assertEquals(true, fits("people", Comparison.LOWER, "80"))
        assertEquals(false, fits("people", Comparison.LOWER, "3"))
        assertEquals(true, fits("people", Comparison.LOWER_OR_EQUAL, "3"))
        assertEquals(false, fits("people", Comparison.GREATER_OR_EQUAL, "3"))
        assertEquals(true, fits("name", Comparison.GREATER, "Big"))
        assertEquals(false, fits("missing", Comparison.NOT_EQUAL, "null"))
    }

    @Test
    fun `a feature can have its own style`() {
        val file =
            """
            {"type": "FeatureCollection", "features": [
              {"type": "Feature", "properties": {"fill": "red", "fill-opacity": 0.25, "stroke-width": 7},
                "geometry": {"type": "Polygon", "coordinates": [[[0, 0], [9, 0], [9, 9], [0, 0]]]}},
              {"type": "Feature", "properties": {"stroke": "blue", "stroke-width": 3},
                "geometry": {"type": "LineString", "coordinates": [[0, 0], [9, 9]]}},
              {"type": "Feature", "properties": {"marker-color": "green", "marker-size": 9},
                "geometry": {"type": "MultiPoint", "coordinates": [[0, 0], [9, 9]]}}]}
            """.trimIndent()

        val (shapes, marks) = partsOf(file)

        assertEquals(
            listOf(listOf("red", 0.25f, 7f), listOf("blue", 0.4f, 3f)),
            (shapes as MapPart.Shapes).shapes.map { listOf(nameOf(it.color), it.opacity, it.lineWidth) },
        )
        assertEquals(listOf(true, false), shapes.shapes.map { it.isArea })
        assertEquals(
            List(2) { "green" to 9f },
            (marks as MapPart.Marks).marks.map { nameOf(it.color) to it.radius },
        )
    }

    @Test
    fun `a file of another host is not loaded`() {
        val layer = MapLayer("Areas", MapFigure.Shapes("https://maps.example.com/areas.geojson"))

        val drawing = drawing(layer)

        assertEquals(listOf("The app loads no map file from maps.example.com."), drawing.notices)
        assertEquals(listOf(COUNTRIES), requests)
    }

    private fun ruleOf(
        property: String,
        comparison: Comparison,
        value: String,
        color: String,
    ) = MapFigure
        .Rule(
            property = property,
            comparison = comparison,
            value = value,
            style = MapStyle(color = Dimension.Color(color)),
        )

    private fun colorsWith(rules: List<MapFigure.Rule>): List<String?> =
        (partsOf(OUTLINES, rules).first() as MapPart.Shapes).shapes.map { nameOf(it.color) }

    private fun nameOf(color: MarkColor?) =
        listOf("red", "blue", "green", "purple").find { MarkColor.named(it) == color }

    private fun partsOf(
        file: String,
        rules: List<MapFigure.Rule> = emptyList(),
    ): List<MapPart> {
        val figure = MapFigure.Shapes("public/$AREAS", MapStyle(color = Dimension.Color("purple")), rules)
        val files = SampleFiles(mapOf(COUNTRIES to OUTLINES, AREAS to file))
        return (drawing(MapLayer("Areas", figure), files = files).scene as MapScene).parts
    }

    private fun drawing(
        layer: MapLayer,
        vararg frames: Frame,
        files: SampleFiles = SampleFiles(mapOf(COUNTRIES to OUTLINES), onRequest = requests::add),
    ) = drawingOf(panelOf(GeomapContent(listOf(layer))), dataOf(*frames), files)
}
