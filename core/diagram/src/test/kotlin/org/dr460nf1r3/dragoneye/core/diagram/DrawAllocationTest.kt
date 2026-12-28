package org.dr460nf1r3.dragoneye.core.diagram

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Arrow
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Point
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Style
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasElement.Border
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasElement.Image
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasElement.Image.Fit
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Form
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GeomapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapLayer
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.diagram.canvas.placedAt
import org.dr460nf1r3.dragoneye.core.diagram.canvas.png
import org.dr460nf1r3.dragoneye.core.diagram.canvas.shape
import org.dr460nf1r3.dragoneye.core.diagram.canvas.tankFrame
import org.dr460nf1r3.dragoneye.core.diagram.geomap.BY_LOAD
import org.dr460nf1r3.dragoneye.core.diagram.geomap.LOAD
import org.dr460nf1r3.dragoneye.core.diagram.nodegraph.edgesFrame
import org.dr460nf1r3.dragoneye.core.diagram.nodegraph.nodesFrame
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneState
import org.dr460nf1r3.dragoneye.core.diagram.plane.rememberPlanePen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

private const val FEW = 50
private const val WARM_UP = 20
private const val MEASURED = 5
private const val SIDE = 800
private val SPACE = Size(width = 800f, height = 800f)
private val DENSITY = Density(2f)

// Enough for a stroke and a rectangle, but not for a path, a brush or a list.
private const val MOST_BYTES = 200

/** Garbage of each frame makes a pan stop, so an element is ready to draw before the first frame. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DrawAllocationTest {
    @get:Rule
    val compose = createComposeRule()

    private val image = Canvas(ImageBitmap(width = SIDE, height = SIDE))
    private val threads =
        Class.forName("java.lang.management.ManagementFactory").getMethod("getThreadMXBean").invoke(null)
    private val allocatedBytes =
        Class.forName("com.sun.management.ThreadMXBean").getMethod("getCurrentThreadAllocatedBytes")

    @Test
    fun `an element of a plane costs almost no memory in each frame`() {
        lateinit var pen: PlanePen
        compose.setContent { pen = rememberPlanePen() }
        val panels =
            mapOf<String, (Int) -> Diagram.Drawing>(
                "nodes" to { nodes(it) },
                "edges" to { nodes(it, edgesFrame(*Array(it) { row -> "$row" to "${row / 2}" })) },
                "triangles" to { shapes(it, Form.TRIANGLE) },
                "clouds" to { shapes(it, Form.CLOUD) },
                "images" to { shapes(it, Form.RECTANGLE, Image(Dimension.Text("a.png"), Image.Fit.TILE)) },
                "lines" to { lines(it) },
                "markers" to { places(it, MapFigure.Markers(BY_LOAD)) },
                "route" to { places(it, MapFigure.Route(BY_LOAD, Arrow.BOTH)) },
                "heat" to { places(it, MapFigure.Heat(Dimension.Scale(1f), radius = 5f, blur = 15f)) },
            )

        val costs =
            panels.mapValues { (_, panel) -> (costOfFrame(panel(2 * FEW), pen) - costOfFrame(panel(FEW), pen)) / FEW }

        assertEquals("$costs", emptyMap<String, Long>(), costs.filterValues { it > MOST_BYTES })
    }

    private fun costOfFrame(
        drawing: Diagram.Drawing,
        pen: PlanePen,
    ): Long {
        val state = PlaneState().apply { size = SPACE }
        state.show(drawing.scene, DENSITY)
        val scope = CanvasDrawScope()

        fun costOfDraw(): Long {
            val before = allocatedBytes.invoke(threads) as Long
            scope.draw(density = DENSITY, layoutDirection = LayoutDirection.Ltr, canvas = image, size = SPACE) {
                with(drawing.scene) { draw(state.place, selected = null, pen = pen) }
            }
            return allocatedBytes.invoke(threads) as Long - before
        }
        repeat(WARM_UP) { costOfDraw() }
        return List(MEASURED) { costOfDraw() }.min()
    }

    private fun nodes(
        count: Int,
        vararg edges: Frame,
    ): Diagram.Drawing {
        val across = fieldOf("fixedX", *Array(count) { it % 10 * 60 })
        val down = fieldOf("fixedY", *Array(count) { it / 10 * 60 })
        return drawingOf(panelOf(NodeGraphContent()), dataOf(nodesFrame(count, across, down), *edges))
    }

    private fun shapes(
        count: Int,
        form: Form,
        image: Image? = null,
    ): Diagram.Drawing {
        val elements =
            List(count) { index ->
                shape("Element $index", text = "Text $index", form = form)
                    .placedAt(left = index % 10 * 60f, top = index / 10 * 40f, width = 50f, height = 30f)
                    .copy(
                        image = image,
                        background = Dimension.Color("red"),
                        border = Border(Dimension.Color("blue"), width = 2f),
                    )
            }
        val files = SampleFiles(images = mapOf("a.png" to png(width = 10, height = 10)))
        return drawingOf(panelOf(CanvasContent(elements)), dataOf(tankFrame()), files)
    }

    private fun lines(count: Int): Diagram.Drawing {
        val line =
            CanvasConnection(
                from = Point(x = 1f, y = 0f),
                to = Point(x = -1f, y = 0f),
                target = "B",
                style = Style.DASHED,
                corners = listOf(Point(x = 0.5f, y = 1f)),
            )
        val elements =
            listOf(shape("A").copy(connections = List(count) { line }), shape("B").placedAt(left = 300f, top = 200f))
        return drawingOf(panelOf(CanvasContent(elements)), dataOf(tankFrame()))
    }

    private fun places(
        count: Int,
        figure: MapFigure,
    ): Diagram.Drawing {
        val fields =
            listOf(
                fieldOf("latitude", *Array(count) { it / 20 * 5 }),
                fieldOf("longitude", *Array(count) { it % 20 * 8 }),
                fieldOf("load", Column.Numbers(List(count) { 40.0 + it % 40 }), LOAD),
            )
        val content = GeomapContent(listOf(MapLayer("Cities", figure)))
        return drawingOf(panelOf(content), dataOf(Frame(refId = "A", name = null, fields = fields)))
    }
}
