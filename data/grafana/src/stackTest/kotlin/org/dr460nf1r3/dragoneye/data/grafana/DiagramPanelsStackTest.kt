package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.geo.GeoFiles
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.GeomapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.ZoneOffset

/** What the diagrams of the app need from a real Grafana: their options, their frames and its static files. */
class DiagramPanelsStackTest {
    private val http = StackHttp(StackUser.VIEWER)
    private val files = PublicFiles(http)

    @Test
    fun `a node graph has its nodes, its edges and its icon`() =
        runTest {
            val panel = panel("Services")
            val (nodes, edges) = panel.data().frames

            assertEquals(NodeGraphContent(), panel.content)
            assertEquals(listOf("nodes", "edges"), listOf(nodes.refId, edges.refId))
            assertEquals(listOf("gate", "shop", "pay", "db"), nodes.fields.single { it.name == "id" }.texts())
            assertEquals(listOf("shop", "pay", "db", "db"), edges.fields.single { it.name == "target" }.texts())
            val icon =
                nodes.fields
                    .single { it.name == "icon" }
                    .texts()
                    .last()
                    .orEmpty()
            assertTrue("<svg" in files.text(TestStack.profile, "img/icons/unicons/$icon.svg").value())
        }

    @Test
    fun `a canvas has its elements, the field of a value and an image of Grafana`() =
        runBlocking {
            val panel = panel("Tank")
            val (tank, level) = (panel.content as CanvasContent).elements
            val metric = level.figure as CanvasFigure.Metric

            assertEquals(CanvasFigure.Form.RECTANGLE, (tank.figure as CanvasFigure.Shape).form)
            val field =
                panel
                    .data()
                    .frames
                    .single()
                    .fields
                    .single { it.name == metric.label.text.field }
            assertEquals(listOf("72"), field.texts())
            val image = files.image(TestStack.profile, "img/cubes.png").value()
            assertEquals("PNG", image.decodeToString(startIndex = 1, endIndex = 4))
        }

    @Test
    fun `a map has its places, the outlines and the tables of names from Grafana`() =
        runBlocking {
            val panel = panel("Cities")
            val (layer) = (panel.content as GeomapContent).layers
            val style = (layer.figure as MapFigure.Markers).style
            val fields =
                panel
                    .data()
                    .frames
                    .single()
                    .fields

            assertEquals(listOf("load", "load"), listOf(style.color.field, style.size.field))
            assertEquals(listOf("52.52", "-12.05", "35.68"), fields.single { it.name == "latitude" }.texts())
            val outlines = files.text(TestStack.profile, "maps/countries.geojson").value()
            assertTrue(GeoFiles.features(outlines).orEmpty().any { it.id == "DEU" })
            val tables = listOf("countries.json", "usa-states.json", "airports.geojson")
            val places =
                tables.zip(listOf("DE", "OH", "TXL")) { table, name ->
                    val path = GeoFiles.gazetteerPath("public/gazetteer/$table")
                    GeoFiles.gazetteer(files.text(TestStack.profile, path).value())?.placeOf(name)
                }
            assertEquals(listOf(51, 40, 52), places.map { it?.run { latitude.toInt() } })
        }

    private suspend fun panel(title: String): Panel =
        GrafanaDashboardCatalog(http, ParserThreads())
            .load(TestStack.profile, "dragoneye-diagrams")
            .value()
            .rows
            .flatMap { it.panels }
            .single { it.title == title }

    private suspend fun Panel.data(): PanelData {
        val end = Clock.systemUTC().instant()
        val request =
            PanelRequest(
                targets = targets,
                range = TimeRange(start = end.minusSeconds(60), end = end),
                intervalMilliseconds = 1_000,
                maxDataPoints = 60,
                zone = ZoneOffset.UTC,
            )
        return GrafanaPanelQueries(http, ParserThreads()).run(TestStack.profile, request).value()
    }

    private fun Field.texts() = List(column.size) { column.cellAt(it).plainText() }
}
