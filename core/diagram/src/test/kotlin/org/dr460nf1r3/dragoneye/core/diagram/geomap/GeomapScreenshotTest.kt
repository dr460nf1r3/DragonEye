package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Arrow
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Align
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Comparison
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GeomapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapLayer
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapView
import org.dr460nf1r3.dragoneye.core.diagram.DiagramPictures
import org.dr460nf1r3.dragoneye.core.diagram.SMALL_PHONE
import org.dr460nf1r3.dragoneye.core.diagram.SampleFiles
import org.dr460nf1r3.dragoneye.core.diagram.dataOf
import org.dr460nf1r3.dragoneye.core.diagram.fieldOf
import org.dr460nf1r3.dragoneye.core.diagram.panelOf
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.WIDE_DARK
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.cos
import kotlin.math.sin

private const val PLANE_PATH = "M12 2L15 10L22 15L14 14L13 20L16 22L8 22L11 20L10 14L2 15L9 10Z"
private const val PLANE = "img/icons/marker/plane.svg"
private val EUROPE = MapView.Place(longitude = 12.0, latitude = 52.0, zoom = 4.0)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class GeomapScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = SMALL_PHONE)
    fun card() = world().small("geomap_card")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun phone() = world().large("geomap_world")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = world().large("geomap_dark", element = "Lima")

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = world().large("geomap_large_font", element = "Tokyo")

    @Test
    @Config(qualifiers = WIDE)
    fun wide() = world().large("geomap_wide")

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun german() = world(baseMap = "osm-standard").large("geomap_german", element = "Berlin")

    @Test
    fun list() = world().list("geomap_list")

    @Test
    @Config(qualifiers = SMALL_PHONE)
    fun empty() =
        picturesOf(GeomapContent(listOf(markers())), Frame("A", null, listOf(fieldOf("lat")))).small("geomap_empty")

    @Test
    @Config(qualifiers = SMALL_PHONE)
    fun noPlaces() =
        picturesOf(GeomapContent(listOf(markers())), Frame("A", null, listOf(fieldOf("load", 1, 2))))
            .small("geomap_no_places")

    @Test
    @DocumentationImage
    @Config(qualifiers = WIDE_DARK)
    fun network() {
        val figure =
            MapFigure.Network(
                nodes =
                    MapStyle(
                        color = Dimension.Color("green"),
                        size = Dimension.Scale(fixed = 8f),
                        label =
                            MapStyle
                                .Label(Dimension.Text(fixed = "", field = "id"), horizontal = Align.START, right = 12f),
                    ),
                edges =
                    MapStyle(
                        color = Dimension.Color(fixed = "blue", field = "load"),
                        size = Dimension.Scale(fixed = 2f, min = 2f, max = 6f, field = "load"),
                        label = MapStyle.Label(Dimension.Text(fixed = "", field = "load")),
                    ),
                arrow = Arrow.FORWARD,
                hasLegend = true,
            )
        picturesOf(GeomapContent(listOf(MapLayer("Lines", figure)), EUROPE), *lines()).large("geomap_network")
    }

    @Test
    fun route() {
        val color = Dimension.Color(fixed = "blue", field = "load")
        val way =
            MapFigure.Route(MapStyle(color = color, size = Dimension.Scale(fixed = 4f)), arrow = Arrow.FORWARD)
        val plane =
            MapStyle(
                symbol = Dimension.Text(PLANE),
                size = Dimension.Scale(fixed = 12f),
                rotation = Dimension.Angle(fixed = 45f),
                color = Dimension.Color("purple"),
            )
        val layers =
            listOf(
                MapLayer("Way", way),
                MapLayer("Planes", MapFigure.Markers(plane)),
                MapLayer("Now", MapFigure.LastPoint),
            )
        picturesOf(GeomapContent(layers, MapView.Data(padding = 30f)), cities()).large("geomap_route")
    }

    @Test
    @Config(qualifiers = WIDE)
    fun areas() {
        val rules =
            listOf("France" to "green", "Germany" to "red").map { (name, color) ->
                MapFigure
                    .Rule(
                        property = "name",
                        comparison = Comparison.EQUAL,
                        value = name,
                        style = MapStyle(color = Dimension.Color(color)),
                    )
            }
        val style = MapStyle(color = Dimension.Color("transparent"))
        val file = MapLayer("Countries", MapFigure.Shapes("public/$COUNTRIES", style, rules))
        picturesOf(GeomapContent(listOf(file, markers()), EUROPE), cities()).large("geomap_areas")
    }

    /** The text of Essen would cover the one of Bochum, so only the first one is there. */
    @Test
    fun labels() {
        val towns =
            Frame(
                refId = "A",
                name = null,
                fields =
                    listOf(
                        fieldOf("city", listOf("Bochum", "Essen", "Rome")),
                        fieldOf("lat", 51.48, 51.46, 41.9),
                        fieldOf("lon", 7.22, 7.01, 12.5),
                    ),
            )
        val style = MapStyle(label = MapStyle.Label(Dimension.Text(fixed = "", field = "city")))
        picturesOf(GeomapContent(listOf(markers(style)), EUROPE), towns).large("geomap_labels")
    }

    @Test
    fun heat() = cloud().warm("geomap_heat")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun heatDark() = cloud().warm("geomap_heat_dark")

    private fun cloud(): DiagramPictures {
        val turns = List(150) { it / 5.0 }
        val frame =
            Frame(
                refId = "A",
                name = null,
                fields =
                    listOf(
                        fieldOf("lat", Column.Numbers(turns.map { 44 + it * sin(it * 5) / 2 })),
                        fieldOf("lon", Column.Numbers(turns.map { 10 + it * cos(it * 5) })),
                    ),
            )
        val figure = MapFigure.Heat(Dimension.Scale(fixed = 0.4f), radius = 5f, blur = 15f)
        return picturesOf(GeomapContent(listOf(MapLayer("Heat", figure)), EUROPE), frame)
    }

    private fun lines(): Array<Frame> {
        val nodes =
            Frame(
                refId = "A",
                name = "nodes",
                fields =
                    listOf(
                        fieldOf("id", listOf("Berlin", "Paris", "Rome", "Oslo")),
                        fieldOf("lat", 52.5, 48.9, 41.9, 59.9),
                        fieldOf("lon", 13.4, 2.4, 12.5, 10.8),
                    ),
            )
        val edges =
            Frame(
                refId = "B",
                name = "edges",
                fields =
                    listOf(
                        fieldOf("id", listOf("1", "2", "3")),
                        fieldOf("source", listOf("Berlin", "Paris", "Berlin")),
                        fieldOf("target", listOf("Paris", "Rome", "Oslo")),
                        fieldOf("load", Column.Numbers(listOf(20.0, 90.0, 55.0)), LOAD),
                    ),
            )
        return arrayOf(nodes, edges)
    }

    private fun world(baseMap: String? = null) =
        picturesOf(GeomapContent(listOf(markers()), baseMap = baseMap), cities())

    private fun picturesOf(
        content: GeomapContent,
        vararg frames: Frame,
    ) = DiagramPictures(
        compose = compose,
        panel = panelOf(content, title = "Cities"),
        data = dataOf(*frames),
        files =
            SampleFiles(
                mapOf(
                    COUNTRIES to resourceText("/countries.geojson"),
                    PLANE to
                        """<svg viewBox="0 0 24 24"><path d="$PLANE_PATH"/></svg>""",
                ),
            ),
    )

    private fun resourceText(path: String) = checkNotNull(javaClass.getResource(path)).readText()
}
