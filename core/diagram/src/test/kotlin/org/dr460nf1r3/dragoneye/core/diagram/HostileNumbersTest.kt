package org.dr460nf1r3.dragoneye.core.diagram

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Arrow
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Point
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasElement.Border
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FlameGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GeomapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapLayer
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.TracesContent
import org.dr460nf1r3.dragoneye.core.diagram.canvas.metric
import org.dr460nf1r3.dragoneye.core.diagram.canvas.placedAt
import org.dr460nf1r3.dragoneye.core.diagram.canvas.shape
import org.dr460nf1r3.dragoneye.core.diagram.canvas.tankFrame
import org.dr460nf1r3.dragoneye.core.diagram.flamegraph.LargeFlameGraph
import org.dr460nf1r3.dragoneye.core.diagram.flamegraph.shopProfile
import org.dr460nf1r3.dragoneye.core.diagram.flamegraph.with
import org.dr460nf1r3.dragoneye.core.diagram.geomap.BY_LOAD
import org.dr460nf1r3.dragoneye.core.diagram.geomap.cities
import org.dr460nf1r3.dragoneye.core.diagram.geomap.markers
import org.dr460nf1r3.dragoneye.core.diagram.nodegraph.edgesFrame
import org.dr460nf1r3.dragoneye.core.diagram.nodegraph.nodesFrame
import org.dr460nf1r3.dragoneye.core.diagram.plane.DiagramPlane
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneState
import org.dr460nf1r3.dragoneye.core.diagram.plane.outlineOn
import org.dr460nf1r3.dragoneye.core.diagram.plane.rememberPlaneState
import org.dr460nf1r3.dragoneye.core.diagram.trace.LargeTrace
import org.dr460nf1r3.dragoneye.core.diagram.trace.purchase
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.awaitCalculation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

private val DATA =
    listOf(
        -1.0,
        0.0,
        -0.0,
        5e-324,
        1e-300,
        60_000.0,
        1e8,
        1e13,
        1.5e308,
        -1.5e308,
        Double.MAX_VALUE,
        Double.NaN,
        Double.POSITIVE_INFINITY,
        Double.NEGATIVE_INFINITY,
    )
private val TIMES = listOf(Long.MIN_VALUE, -1L, 0L, 9_200_000_000_000_000_000, Long.MAX_VALUE)
private val DECIMALS = listOf(Int.MIN_VALUE, -1, 0, 100, 2_000_000_000, Int.MAX_VALUE)

// The parsers let these through.
private val OPTIONS = listOf(-1e6f, -1f, 0f, 1e-30f, 1e6f)

/** Each panel is drawn as a whole and with the largest zoom, and a touch looks for its elements. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HostileNumbersTest {
    @get:Rule
    val compose = createComposeRule()

    private var picture by mutableStateOf<Diagram.Picture?>(null)
    private var state: PlaneState? = null
    private var pictures = 0

    @Test
    fun `a node graph is drawn with each number of the data`() {
        val nodes =
            nodesFrame(
                3,
                fieldOf("fixedX", 0, 50, 300),
                fieldOf("fixedY", 0, 0, 100),
            )
        val edges = edgesFrame("0" to "1", "1" to "2", "2" to "2", stat = 1.0)
        val more = listOf(fieldOf("thickness", 1, 2, 3), fieldOf("strokeDasharray", listOf("5 5", "1e-30", "NaN 3")))

        assertDrawn(NodeGraphContent(), nodes, edges.copy(fields = edges.fields + more))
        assertDrawn(NodeGraphContent(), nodesFrame(3), edges)
    }

    @Test
    fun `a map is drawn with each number of the data`() {
        val weight = Dimension.Scale(fixed = 1f, min = 0f, max = 1f, field = "load")
        val turned = BY_LOAD.copy(rotation = Dimension.Angle(field = "load"))
        val figures =
            listOf(
                MapFigure.Markers(turned),
                MapFigure.Route(BY_LOAD, Arrow.BOTH),
                MapFigure.Heat(weight, radius = 5f, blur = 15f),
                MapFigure.LastPoint,
            )

        assertDrawn(GeomapContent(figures.map { MapLayer("Cities", it) }), cities())
    }

    @Test
    fun `a canvas is drawn with each number of the data`() {
        val width = Dimension.Scale(fixed = 1f, min = 1f, max = 10f, field = "level")
        val line = lineTo("Pump").copy(width = width, radius = width)

        assertDrawn(
            CanvasContent(listOf(metric("Tank", field = "level").copy(connections = listOf(line)), shape("Pump"))),
            tankFrame(),
        )
    }

    @Test
    fun `a flame graph is drawn with each number of the data`() {
        val later = List(shopProfile().rowCount) { 5 }

        assertDrawn(FlameGraphContent(isGraphOnly = true), shopProfile())
        assertDrawn(FlameGraphContent(isGraphOnly = true), shopProfile().with(laterValues = later, laterOwn = later))
    }

    @Test
    fun `a trace is drawn with each number of the data`() {
        assertDrawn(TracesContent, purchase())
    }

    @Test
    fun `a canvas is drawn with each number of the options`() {
        OPTIONS.forEach { number ->
            val tank = shape("Tank", text = "Tank").placedAt(left = 0f, top = 0f)
            val elements =
                listOf(
                    tank.placedAt(left = number, top = number),
                    tank.placedAt(left = 0f, top = 0f, width = number, height = number, rotation = number),
                    tank.copy(border = Border(Dimension.Color("red"), width = number, radius = number)),
                    tank.copy(
                        figure =
                            CanvasFigure.Metric(
                                CanvasFigure.Label(Dimension.Text("A long text"), size = number),
                            ),
                    ),
                ) + lines(number).map { tank.copy(connections = listOf(it)) }
            elements.forEach { draw("$number $it", CanvasContent(listOf(it, shape("Pump"))), tankFrame()) }
        }
    }

    @Test
    fun `a map is drawn with each number of the options`() {
        OPTIONS.forEach { number ->
            val label = MapStyle.Label(text = Dimension.Text("Text"), size = number, right = number, down = number)
            val size = Dimension.Scale(fixed = number, min = number, max = number)
            val angle = Dimension.Angle(fixed = 0f, min = number, max = -number, isClamped = true, field = "load")
            val styles =
                listOf(
                    MapStyle(size = size),
                    MapStyle(size = size.copy(max = -number, field = "load")),
                    MapStyle(opacity = number, lineWidth = number),
                    MapStyle(rotation = angle),
                    MapStyle(rotation = angle.copy(isClamped = false)),
                    MapStyle(label = label),
                )
            val layers =
                styles.map(::markers) + styles.map { MapLayer("Way", MapFigure.Route(it, Arrow.BOTH)) } +
                    MapLayer("Heat", MapFigure.Heat(size, radius = 5f, blur = 15f)) +
                    MapLayer("Heat", MapFigure.Heat(Dimension.Scale(fixed = 1f), radius = number, blur = number))
            layers.forEach { draw("$number $it", GeomapContent(listOf(it)), cities()) }
        }
    }

    @Test
    fun `each panel is drawn with each number of decimals`() {
        val panels =
            listOf(
                NodeGraphContent() to listOf(nodesFrame(2), edgesFrame("0" to "1", stat = 1.0)),
                GeomapContent(listOf(markers())) to listOf(cities()),
                CanvasContent(listOf(metric("Tank", field = "level"))) to listOf(tankFrame()),
                FlameGraphContent(isGraphOnly = true) to listOf(shopProfile()),
                TracesContent to listOf(purchase()),
            )
        panels.forEach { (content, frames) ->
            DECIMALS.forEach { count ->
                draw(
                    case = "$count decimals",
                    content = content,
                    frames = frames.toTypedArray(),
                    options = FieldOptions(decimals = count),
                )
            }
        }
        assertEquals("Each case has a picture", panels.size * DECIMALS.size, pictures)
    }

    private fun lineTo(target: String) =
        CanvasConnection(
            from = Point(x = 1f, y = 0f),
            to = Point(x = -1f, y = 0f),
            target = target,
            corners = listOf(Point(x = 0.5f, y = 1f)),
        )

    private fun lines(number: Float): List<CanvasConnection> {
        val line = lineTo("Pump")
        val point = Point(x = number, y = number)
        val size = Dimension.Scale(fixed = number)
        return listOf(
            line.copy(from = point, to = point),
            line.copy(corners = listOf(point, point)),
            line.copy(firstFrom = point, firstTo = Point(x = -number, y = 0f), corners = listOf(point)),
            line.copy(width = size),
            line.copy(radius = size),
        )
    }

    // Each number of the frames once is each hostile number.
    private fun assertDrawn(
        content: PanelContent,
        vararg frames: Frame,
    ) {
        val before = pictures
        frames.forEachIndexed { index, frame ->
            frame.fields.forEach { field ->
                field.column.hostile().forEach { column ->
                    val changed = frames.toMutableList().also { it[index] = frame.with(field.name, column) }
                    draw("${field.name} = $column", content, *changed.toTypedArray())
                }
            }
        }
        assertTrue("No number of the frames gave a picture", pictures > before)
    }

    private fun Column.hostile(): List<Column> =
        when (this) {
            is Column.Numbers -> DATA.map { Column.Numbers(values.dropLast(1) + it) }
            is Column.Times -> TIMES.map { Column.Times(epochMilliseconds.dropLast(1) + it) }
            is Column.Booleans, is Column.Nested, is Column.Texts -> emptyList()
        }

    private fun Frame.with(
        field: String,
        column: Column,
    ) = copy(fields = fields.map { if (it.name == field) it.copy(column = column) else it })

    private fun draw(
        case: String,
        content: PanelContent,
        vararg frames: Frame,
        options: FieldOptions = FieldOptions(),
    ) {
        val result =
            runCatching {
                when (val shown = diagram(panelOf(content, options = options), dataOf(*frames))) {
                    null -> {
                        throw AssertionError("The panel waits for nothing")
                    }

                    is Diagram.Message -> {
                        assertTrue(shown.text, shown.text.isNotBlank())
                    }

                    is Diagram.Picture -> {
                        show(shown)
                        compose.onRoot().captureToImage()
                        if (shown is Diagram.Drawing) {
                            zoom(shown)
                            compose.onRoot().captureToImage()
                        }
                        pictures++
                    }
                }
            }
        assertTrue("$case: ${result.exceptionOrNull()?.stackTraceToString().orEmpty()}", result.isSuccess)
    }

    private fun show(shown: Diagram.Picture) {
        val isFirst = picture == null
        picture = shown
        if (isFirst) {
            compose.setContent {
                Themed { picture?.let { key(it) { Shown(it, onPlane = { plane -> state = plane }) } } }
            }
        }
        compose.awaitCalculation()
    }

    private fun zoom(shown: Diagram.Drawing) =
        compose.runOnIdle {
            val state = checkNotNull(state)
            shown.scene.items.forEach { it.area.outlineOn(state.place).distanceTo(Offset.Zero) }
            state.transform(focus = Offset(x = 160f, y = 200f), distance = Offset.Zero, zoom = 1e6f)
        }
}

private val Frame.rowCount: Int get() = fields.first().column.size

@Composable
private fun Shown(
    picture: Diagram.Picture,
    onPlane: (PlaneState) -> Unit,
) = when (picture) {
    is Diagram.Drawing -> {
        val plane = rememberPlaneState(picture.scene)
        SideEffect { onPlane(plane) }
        DiagramPlane(
            scene = picture.scene,
            state = plane,
            selected =
                picture.scene.byId.keys
                    .firstOrNull(),
            modifier = Modifier.fillMaxSize(),
        )
    }

    is Diagram.Flames -> {
        LargeFlameGraph(picture.scene, picture.description)
    }

    is Diagram.Spans -> {
        LargeTrace(picture.scene)
    }
}
