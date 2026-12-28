package org.dr460nf1r3.dragoneye.core.diagram.geomap

import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkName
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Arrow
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Align
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GeomapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapLayer
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapStyle
import org.dr460nf1r3.dragoneye.core.diagram.Diagram
import org.dr460nf1r3.dragoneye.core.diagram.SampleFiles
import org.dr460nf1r3.dragoneye.core.diagram.ThreadCost
import org.dr460nf1r3.dragoneye.core.diagram.dataOf
import org.dr460nf1r3.dragoneye.core.diagram.diagram
import org.dr460nf1r3.dragoneye.core.diagram.drawingOf
import org.dr460nf1r3.dragoneye.core.diagram.fieldOf
import org.dr460nf1r3.dragoneye.core.diagram.panelOf
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneArea
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneFact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val NEAR = 0.01f

@RunWith(RobolectricTestRunner::class)
class GeomapDiagramTest {
    private val requests = mutableListOf<String>()
    private val files =
        SampleFiles(mapOf(COUNTRIES to OUTLINES, COUNTRY_TABLE to PLACES), onRequest = requests::add)

    @Test
    fun `a marker has its place, its size and the values of its row`() {
        val item = drawing(markers()).scene.items.first()

        assertEquals("Berlin", item.title)
        assertEquals(
            listOf(
                PlaneFact(name = "latitude", value = "52.5"),
                PlaneFact(name = "longitude", value = "13.4"),
                PlaneFact(name = "load", value = "40%"),
            ),
            item.facts.drop(1),
        )
        val area = item.area as PlaneArea.Mark
        assertEquals(137.53f, area.center.x, NEAR)
        assertEquals(83.96f, area.center.y, NEAR)
        assertEquals(4f, area.radius)
    }

    @Test
    fun `the description has the places and the range of the values`() {
        assertEquals("Map: Cities, 3 places, load 40% to 80%", drawing(markers()).description)
    }

    @Test
    fun `the legend has the values of the colour, or the colour of the layer`() {
        val fixed = MapStyle(color = Dimension.Color("blue"))

        assertEquals(listOf("40%", "80%"), drawing(markers()).legend.map { it.name })
        assertEquals(listOf(MarkName("Cities", MarkColor.named("blue"))), drawing(markers(fixed)).legend)
        assertEquals(
            emptyList<MarkName>(),
            drawing(MapLayer("Cities", MapFigure.Markers(fixed, hasLegend = false))).legend,
        )
    }

    @Test
    fun `equal markers at one place are one marker`() {
        val twins =
            Frame(
                refId = "A",
                name = null,
                fields = listOf(fieldOf("lat", 1, 1, 1), fieldOf("lon", 2, 2, 2), fieldOf("load", 5, 5, 9)),
            )

        val scene = drawing(markers(), frames = arrayOf(twins)).scene as MapScene

        assertEquals(2, (scene.parts.single() as MapPart.Marks).marks.size)
        assertEquals(3, scene.items.size)
    }

    @Test
    fun `a layer only shows the first frame, or the one of its query`() {
        val more = cities("B").run { copy(fields = fields.map { if (it.name == "city") name("Oslo") else it }) }
        val layers = listOf(markers(), markers().copy(query = "B"), markers().copy(query = "gone"))

        val titles =
            layers.map { layer ->
                drawing(layer, frames = arrayOf(cities(), more)).run { scene.items.first().title }
            }

        assertEquals(listOf("Berlin", "Oslo", "Berlin"), titles)
    }

    @Test
    fun `a symbol comes from the icons of Grafana`() {
        val star = "img/icons/marker/star.svg"
        val files = SampleFiles(mapOf(star to STAR), onRequest = requests::add)
        val symbols =
            listOf(star, "img/icons/marker/square.svg", "https://cdn.example.com/pin.svg").map { path ->
                val layer = markers(MapStyle(symbol = Dimension.Text(path), horizontal = Align.START))
                val scene = drawing(layer, files = files).scene as MapScene
                (scene.parts.single() as MapPart.Marks).marks.first().look
            }

        assertTrue("$symbols", symbols[0].symbol is MapSymbol.Icon)
        assertEquals(listOf(MapSymbol.Square, MapSymbol.Disc), symbols.drop(1).map { it.symbol })
        assertEquals(-1f, symbols[0].side.x)
        assertEquals(setOf(star, COUNTRIES), requests.toSet())
    }

    @Test
    fun `a route goes through the rows in their order`() {
        val style = MapStyle(size = BY_LOAD.size, color = Dimension.Color("blue"))
        val holes = fieldOf("latitude", 52.52, null, 35.68)
        val frame = cities().run { copy(fields = fields.map { if (it.name == "latitude") holes else it }) }

        val drawing = drawing(MapLayer("Way", MapFigure.Route(style, Arrow.FORWARD)), frames = arrayOf(frame))

        val track = ((drawing.scene as MapScene).parts.single() as MapPart.Tracks).tracks.single()
        assertEquals(Arrow.FORWARD, track.arrow)
        assertEquals(listOf(4f, 8f), track.stops.map { it.width })
        assertEquals(listOf("Berlin", "Tokyo"), drawing.scene.items.map { it.title })
        assertEquals(listOf("Way: 1 row has no known place"), drawing.notices)
        assertEquals("Map: Way, 2 places, load 40% to 60%", drawing.description)
    }

    @Test
    fun `a route without a known place has no line`() {
        val nowhere =
            cities().run {
                copy(fields = fields.map { if (it.name == "latitude") fieldOf("latitude", null, null, null) else it })
            }

        val drawing = drawing(MapLayer("Way", MapFigure.Route()), frames = arrayOf(nowhere))

        assertEquals(emptyList<MapPart>(), (drawing.scene as MapScene).parts)
        assertEquals(listOf("Way: 3 rows have no known place"), drawing.notices)
    }

    @Test
    fun `the last point is the one of the last row`() {
        val scene = drawing(MapLayer("Now", MapFigure.LastPoint)).scene as MapScene

        assertEquals(listOf("Tokyo"), scene.items.map { it.title })
        val mark = (scene.parts.single() as MapPart.Marks).marks.single()
        assertEquals(MapSymbol.Target, mark.look.symbol)
    }

    @Test
    fun `a heatmap has the weight of each row`() {
        val weight = Dimension.Scale(fixed = 1f, min = 0f, max = 1f, field = "load")

        val scene = drawing(MapLayer("Heat", MapFigure.Heat(weight, radius = 5f, blur = 15f))).scene as MapScene

        assertEquals(listOf(0f, 1f, 0.5f), (scene.parts.single() as MapPart.Heat).weights)
        assertEquals(3, scene.items.size)
    }

    @Test
    fun `a base map of another server is not loaded, and the panel says so`() {
        val content = GeomapContent(layers = listOf(markers()), baseMap = "osm-standard")

        val drawing = drawing(content, cities())

        assertEquals(
            listOf("The map shows the outlines of the countries and not the base map “osm-standard”."),
            drawing.notices,
        )
        assertEquals(listOf(COUNTRIES), requests)
    }

    @Test
    fun `a layer that the app does not draw is in a notice`() {
        val layers = listOf("photos", "dayNight").map { MapLayer(it, MapFigure.Other(it)) }

        val drawing = drawing(GeomapContent(layers + markers()), cities())

        assertEquals(listOf("Layers that the app does not draw: photos, dayNight"), drawing.notices)
    }

    @Test
    fun `a map without the outlines still shows its markers`() {
        val drawing = drawing(markers(), files = SampleFiles())

        assertEquals(listOf("The file “countries.geojson” did not load."), drawing.notices)
        assertEquals(3, drawing.scene.items.size)
    }

    @Test
    fun `a panel without a row has a message`() {
        val content = GeomapContent(listOf(markers()))

        assertEquals(Diagram.Message("No data"), diagram(panelOf(content), dataOf(), files = files))
        val empty = Frame("A", null, listOf(fieldOf("latitude"), fieldOf("longitude")))
        assertEquals(Diagram.Message("No data"), diagram(panelOf(content), dataOf(empty), files = files))
    }

    @Test
    fun `a map of only a file needs no data`() {
        val file = MapLayer("Countries", MapFigure.Shapes("public/$COUNTRIES"))

        val drawing = drawingOf(panelOf(GeomapContent(listOf(file))), dataOf(), files)

        assertEquals("Map: Countries, 2 places", drawing.description)
    }

    /** A calculation that compares each place with each other one needs 16 times the time for 4 times the places. */
    @Test
    fun `the time for the largest result grows with the number of places only`() {
        val largest = 20_000
        val few = resultOf(largest / 4)
        val many = resultOf(largest)

        val short = ThreadCost.timeOf { drawing(markers(), few) }
        val long = ThreadCost.timeOf { drawing(markers(), many) }

        assertEquals(largest, drawing(markers(), many).scene.items.size)
        assertTrue("$short for few and $long for many", long < short * 10)
    }

    @Test
    fun `a map draws a limited number of places and says it`() {
        val drawing = drawing(markers(), resultOf(20_001))

        assertEquals(20_000, drawing.scene.items.size)
        assertEquals(listOf("Cities: only the first 20000 of 20001 places"), drawing.notices)
    }

    private fun resultOf(rows: Int) =
        Frame(
            refId = "A",
            name = null,
            fields =
                listOf(
                    fieldOf("lat", *Array(rows) { it % 160 - 80 }),
                    fieldOf("lon", *Array(rows) { it % 359 - 179 }),
                    fieldOf("load", *Array(rows) { it }),
                ),
        )

    private fun name(city: String) = fieldOf("city", listOf(city, city, city))

    private fun drawing(
        layer: MapLayer,
        vararg frames: Frame = arrayOf(cities()),
        files: SampleFiles = this.files,
    ) = drawing(GeomapContent(listOf(layer)), *frames, files = files)

    private fun drawing(
        content: GeomapContent,
        vararg frames: Frame,
        files: SampleFiles = this.files,
    ) = drawingOf(panelOf(content), dataOf(*frames), files)

    private companion object {
        const val STAR = """<svg viewBox="0 0 24 24"><path d="M12 0L24 24H0Z"/></svg>"""
    }
}
