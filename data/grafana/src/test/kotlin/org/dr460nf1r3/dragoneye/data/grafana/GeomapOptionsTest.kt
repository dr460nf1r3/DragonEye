package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Arrow
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Align
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Comparison
import org.dr460nf1r3.dragoneye.core.dashboard.model.GeomapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapLayer
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapLocation
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The panel of Grafana 8 is ported from public/app/plugins/panel/geomap/migrations.test.ts of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
class GeomapOptionsTest {
    @Test
    fun `reads a layer of markers with its style`() {
        val layer =
            """
            {"type": "markers", "name": "Load", "opacity": 0.5, "filterData": {"id": "byRefId", "options": "B"},
              "location": {"mode": "coords", "latitude": "north", "longitude": "east"},
              "config": {"showLegend": false, "style": {
                "color": {"field": "load", "fixed": "blue"}, "size": {"field": "load", "fixed": 7, "min": 3, "max": 20},
                "opacity": 0.9, "lineWidth": 3, "symbol": {"mode": "fixed", "fixed": "img/icons/marker/star.svg"},
                "symbolAlign": {"horizontal": "left", "vertical": "top"},
                "rotation": {"fixed": 30, "min": -90, "max": 90, "mode": "clamped", "field": "wind"},
                "text": {"mode": "field", "field": "city", "fixed": ""},
                "textConfig": {"fontSize": 16, "textAlign": "left", "textBaseline": "bottom", "offsetX": 4, "offsetY": -6}
              }}}
            """.trimIndent()

        val style =
            MapStyle(
                color = Dimension.Color(fixed = "blue", field = "load"),
                size = Dimension.Scale(fixed = 7f, min = 3f, max = 20f, field = "load"),
                opacity = 0.9f,
                lineWidth = 3f,
                symbol = Dimension.Text("img/icons/marker/star.svg"),
                horizontal = Align.START,
                vertical = Align.START,
                rotation = Dimension.Angle(fixed = 30f, min = -90f, max = 90f, isClamped = true, field = "wind"),
                label =
                    MapStyle.Label(
                        text = Dimension.Text(fixed = "", field = "city"),
                        size = 16f,
                        horizontal = Align.START,
                        vertical = Align.END,
                        right = 4f,
                        down = -6f,
                    ),
            )
        assertEquals(
            MapLayer(
                name = "Load",
                figure = MapFigure.Markers(style, hasLegend = false),
                location = MapLocation.Coordinates(latitude = "north", longitude = "east"),
                query = "B",
                opacity = 0.5f,
            ),
            layerOf(layer),
        )
    }

    @Test
    fun `a layer without options has the ones of Grafana`() {
        val types = listOf("markers", "route", "network", "heatmap", "last-point-tracker", "geojson", "photos")

        val figures = types.map { layerOf("""{"type": "$it"}""").figure }

        val weight = Dimension.Scale(fixed = 1f, min = 0f, max = 1f)
        assertEquals(
            listOf(
                MapFigure.Markers(),
                MapFigure.Route(MapStyle(opacity = 1f, lineWidth = 2f)),
                MapFigure.Network(),
                MapFigure.Heat(weight = weight, radius = 5f, blur = 15f),
                MapFigure.LastPoint,
                MapFigure.Shapes("public/maps/countries.geojson"),
                MapFigure.Other("photos"),
            ),
            figures,
        )
        assertEquals(MapLayer(name = "", figure = MapFigure.Markers()), layerOf("{}"))
    }

    @Test
    fun `a label without a text is no label`() {
        listOf("""{"mode": "fixed", "fixed": ""}""", """{"mode": "field", "fixed": "a"}""").forEach { text ->
            val figure = layerOf("""{"config": {"style": {"text": $text}}}""").figure as MapFigure.Markers
            assertNull(text, figure.style.label)
        }
    }

    @Test
    fun `reads the arrows of a route and of a network`() {
        fun arrowsOf(type: String) =
            listOf(0, 1, -1, 2).map { layerOf("""{"type": "$type", "config": {"arrow": $it}}""").figure }

        assertEquals(
            listOf(Arrow.NONE, Arrow.FORWARD, Arrow.REVERSE, Arrow.BOTH),
            arrowsOf("network").map { (it as MapFigure.Network).arrow },
        )
        assertEquals(
            listOf(Arrow.NONE, Arrow.FORWARD, Arrow.REVERSE),
            arrowsOf("route").take(3).map { (it as MapFigure.Route).arrow },
        )
    }

    @Test
    fun `reads the rules of a file with features`() {
        val file =
            """
            {"type": "geojson", "config": {"src": "public/maps/usa-states.geojson", "style": {"color": {"fixed": "red"}},
              "rules": [
                {"check": {"property": "density", "operation": "gte", "value": 100}, "style": {"color": {"fixed": "blue"}}},
                {"check": {"property": "name", "operation": "neq", "value": "Ohio"}, "style": {}},
                {"check": {"property": "open", "operation": "eq", "value": true}},
                {"style": {}}
              ]}}
            """.trimIndent()

        val blue = MapStyle(color = Dimension.Color("blue"))
        assertEquals(
            MapFigure.Shapes(
                address = "public/maps/usa-states.geojson",
                style = MapStyle(color = Dimension.Color("red")),
                rules =
                    listOf(
                        MapFigure
                            .Rule(
                                property = "density",
                                comparison = Comparison.GREATER_OR_EQUAL,
                                value = "100",
                                style = blue,
                            ),
                        MapFigure
                            .Rule(
                                property = "name",
                                comparison = Comparison.NOT_EQUAL,
                                value = "Ohio",
                                style = MapStyle(),
                            ),
                    ),
            ),
            layerOf(file).figure,
        )
    }

    @Test
    fun `reads the markers of Grafana 8`() {
        val options =
            """
            {"layers": [{"type": "markers", "location": {"mode": "auto"}, "config": {
              "color": {"field": "Price", "fixed": "dark-green"}, "fillOpacity": 0.6, "shape": "triangle",
              "showLegend": true, "size": {"field": "Count", "fixed": 5, "max": 15, "min": 2}}}]}
            """.trimIndent()

        val style =
            MapStyle(
                color = Dimension.Color(fixed = "dark-green", field = "Price"),
                size = Dimension.Scale(fixed = 5f, min = 2f, max = 15f, field = "Count"),
                opacity = 0.6f,
                symbol = Dimension.Text("img/icons/marker/triangle.svg"),
            )
        assertEquals(
            GeomapContent(layers = listOf(MapLayer(name = "", figure = MapFigure.Markers(style)))),
            geomapOf(json(options)),
        )
    }

    private fun layerOf(layer: String): MapLayer =
        geomapOf(json("""{"layers": [$layer]}"""))
            .layers
            .ifEmpty { listOf(MapLayer("none", MapFigure.LastPoint)) }
            .single()
}
