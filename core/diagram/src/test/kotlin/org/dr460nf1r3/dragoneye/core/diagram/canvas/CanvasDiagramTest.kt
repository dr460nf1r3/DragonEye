package org.dr460nf1r3.dragoneye.core.diagram.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Arrow
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Direction
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Point
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasElement
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasElement.Image
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Label
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasPlace
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasPlace.Anchor
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasPlace.Side
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension
import org.dr460nf1r3.dragoneye.core.diagram.Diagram
import org.dr460nf1r3.dragoneye.core.diagram.PanelFiles
import org.dr460nf1r3.dragoneye.core.diagram.SampleFiles
import org.dr460nf1r3.dragoneye.core.diagram.ThreadCost
import org.dr460nf1r3.dragoneye.core.diagram.dataOf
import org.dr460nf1r3.dragoneye.core.diagram.diagram
import org.dr460nf1r3.dragoneye.core.diagram.panelOf
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneArea
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneFact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.time.Duration.Companion.seconds

private const val BOLT = """<svg viewBox="0 0 1 1"><path d="M0 0H1V1Z"/></svg>"""

@RunWith(RobolectricTestRunner::class)
class CanvasDiagramTest {
    private val sideways = CanvasConnection(from = Point(x = 1f, y = 0f), to = Point(x = -1f, y = 0f))

    @Test
    fun `an element has its name, its value and its place`() {
        val item = itemOf(metric("Level", field = "level"))

        assertEquals("Level", item.title)
        assertEquals(listOf(PlaneFact(name = "level", value = "72%")), item.facts)
        assertEquals(PlaneArea.Box(Rect(left = 0f, top = 0f, right = 100f, bottom = 40f)), item.area)
    }

    @Test
    fun `a fixed text is the title of its element`() {
        assertEquals(
            "Tank",
            itemOf(shape("Element 1", text = "Tank"))
                .title,
        )
    }

    @Test
    fun `the list leaves out what has no text`() {
        val scene = drawing(shape("Frame"), metric("Level", field = "level")).scene

        assertEquals(listOf("Frame", "Level"), scene.items.map { it.title })
        assertEquals(listOf("Level"), scene.listed.map { it.title })
        assertEquals(listOf("Frame"), drawing(shape("Frame")).scene.listed.map { it.title })
    }

    @Test
    fun `a value says why it is empty`() {
        val facts =
            listOf("missing", "empty").map { field ->
                itemOf(metric("Level", field = field)).facts
            }

        assertEquals(
            listOf(
                listOf(PlaneFact(name = "missing", value = "Field not found")),
                listOf(PlaneFact(name = "empty", value = "No data")),
            ),
            facts,
        )
    }

    @Test
    fun `a colour from a field is a fact of its element`() {
        val shape = shape("Pump").copy(background = Dimension.Color(fixed = "grey", field = "level"))

        assertEquals(
            listOf(PlaneFact(name = "level", value = "72%")),
            itemOf(shape).facts,
        )
    }

    @Test
    fun `the description has the values, because the dashboard has no list`() {
        val drawing = drawing(shape("Frame"), shape("a", text = "Tank"), metric("Level", field = "level"))

        assertEquals("Canvas: Tank, Level 72%", drawing.description)
        assertEquals("Canvas", drawing(shape("Frame")).description)
    }

    @Test
    fun `the whole picture has each element, also one outside of the panel`() {
        val far = metric("Far", field = "level").placedAt(left = 5_000f, top = 0f)

        val bounds = drawing(metric("Level", field = "level"), far).scene.bounds

        assertTrue("$bounds", bounds.contains(Offset(x = 5_099f, y = 20f)))
        assertTrue("$bounds", bounds.contains(Offset(x = 1f, y = 1f)))
    }

    @Test
    fun `the last frame with a value wins`() {
        val line =
            sideways.copy(
                target = "B",
                width = Dimension.Scale(fixed = 2f, min = 1f, max = 9f, field = "flow"),
                direction = Direction(Arrow.FORWARD, field = "flow"),
            )

        val connection =
            connections(shape("A").copy(connections = listOf(line)), shape("B").placedAt(left = 300f, top = 0f))
                .single()

        assertEquals(listOf(Offset(x = 100f, y = 20f), Offset(x = 300f, y = 20f)), connection.points)
        assertEquals(1f, connection.width)
        assertEquals(Arrow.REVERSE, connection.arrow)
    }

    @Test
    fun `a line to no element ends at a place in the panel`() {
        val line = CanvasConnection(from = Point(0f, 0f), to = Point(0f, 0f))

        val end = connections(shape("A").copy(connections = listOf(line))).single().points.last()

        assertEquals(Offset(x = 389f, y = 131f), end)
    }

    @Test
    fun `a line to an element that is gone is not there`() {
        val line = CanvasConnection(from = Point(0f, 0f), to = Point(0f, 0f), target = "gone")

        assertEquals(emptyList<DrawnLine>(), connections(shape("A").copy(connections = listOf(line))))
    }

    @Test
    fun `an icon of another host is not loaded and has the name of the host`() {
        val asked = mutableListOf<String>()
        val files = SampleFiles(mapOf("img/icons/unicons/bolt.svg" to BOLT), onRequest = asked::add)
        val icons =
            listOf("https://images.example.com/a/logo.svg", "img/icons/unicons/bolt.svg", "//evil.example.org/a.svg")

        val scene = drawing(*icons.map(::icon).toTypedArray(), files = files).scene

        assertEquals(listOf("img/icons/unicons/bolt.svg"), asked)
        assertEquals(
            listOf(
                listOf(PlaneFact(name = "Image", value = "images.example.com")),
                emptyList(),
                listOf(PlaneFact(name = "Image", value = "evil.example.org")),
            ),
            scene.items.map { it.facts },
        )
    }

    @Test
    fun `an image that is not there has its host or its file in the list`() {
        val images = listOf("https://images.example.com/a.png", "img/bg/plan.svg")
        val scene = drawing(*images.map { shape("A").copy(image = Image(Dimension.Text(it))) }.toTypedArray()).scene

        assertEquals(
            listOf("images.example.com", "plan.svg").map { listOf(PlaneFact(name = "Image", value = it)) },
            scene.items.map { it.facts },
        )
        assertEquals(listOf("images.example.com", "plan.svg"), (scene as CanvasScene).elements.map { it.text })
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `an image of two elements has the pixels for the larger one`() {
        val files = SampleFiles(images = mapOf("img/bg/plan.png" to png(width = 1_600, height = 1_600)))
        val sizes = listOf(200f to 20f, 20f to 200f, 20f to 20f)
        val elements =
            sizes.map { (width, height) ->
                shape("A")
                    .placedAt(left = 0f, top = 0f, width = width, height = height)
                    .copy(image = Image(Dimension.Text("img/bg/plan.png")))
            }

        val scene = drawing(*elements.toTypedArray(), files = files).scene as CanvasScene

        assertEquals(listOf(800, 800, 800), scene.elements.map { it.image?.run { pixels.width } })
    }

    @Test
    fun `a button says that it does nothing`() {
        val button = CanvasElement("Element 1", CanvasFigure.Button(Label(Dimension.Text("Restart"))))

        val item = itemOf(button)

        assertEquals("Restart" to "The app does not run the action of a button.", item.title to item.note)
    }

    @Test
    fun `an element that the app cannot draw has its value`() {
        val turbine = CanvasElement("Turbine", CanvasFigure.Other(typeName = "windTurbine", field = "level"))

        val item = itemOf(turbine)

        assertEquals("windTurbine", item.note)
        assertEquals(listOf(PlaneFact(name = "level", value = "72%")), item.facts)
    }

    @Test
    fun `a canvas without elements has no picture`() {
        assertEquals(Diagram.Message("No data"), diagram(panelOf(CanvasContent()), dataOf()))
    }

    @Test
    fun `the background of the panel is no element of the list`() {
        val both = CanvasPlace(Side(anchor = Anchor.BOTH), Side(anchor = Anchor.BOTH))
        val frame = shape("Frame").copy(place = both, background = Dimension.Color("blue"))
        val content = CanvasContent(listOf(shape("A")), frame)

        val scene = drawingOf(content).scene

        assertEquals(listOf("A"), scene.items.map { it.title })
        assertTrue("${scene.bounds}", scene.bounds.contains(Offset(x = 777f, y = 261f)))
    }

    /** The most elements of a canvas that an editor can still use. The limit is far above the usual time. */
    @Test
    fun `a text lies on the highest area below it`() {
        val areas = listOf("red", "blue").map { shape(it).copy(background = Dimension.Color(it)) }

        val scene = drawing(*areas.toTypedArray(), shape("Text", text = "Tank")).scene as CanvasScene

        assertEquals(listOf("red", "blue", "blue"), scene.grounds.map { ground -> ground?.run { item.title } })
    }

    @Test
    fun `a large canvas is ready before a user waits`() {
        val line =
            sideways.copy(
                corners = listOf(Point(x = 0.5f, y = 0f)),
            )
        val elements =
            Array(1_000) { index ->
                metric(name = "$index", field = "level")
                    .placedAt(left = index % 40 * 110f, top = index / 40 * 50f)
                    .copy(connections = listOf(line.copy(target = "${index * 7 % 1_000}")))
            }

        val time = ThreadCost.timeOf { drawing(*elements) }

        assertTrue("$time", time < 2.seconds)
    }

    private fun connections(vararg elements: CanvasElement) = (drawing(*elements).scene as CanvasScene).lines

    private fun drawing(
        vararg elements: CanvasElement,
        files: PanelFiles = SampleFiles(),
    ) = drawingOf(CanvasContent(elements.asList()), files)

    private fun drawingOf(
        content: CanvasContent,
        files: PanelFiles = SampleFiles(),
    ): Diagram.Drawing {
        val shown = diagram(panelOf(content), dataOf(tankFrame()), files = files)
        return checkNotNull(shown as? Diagram.Drawing) { "The canvas has no drawing" }
    }

    private fun itemOf(element: CanvasElement) = drawing(element).run { scene.items.single() }

    private fun icon(path: String) =
        CanvasElement("Icon", CanvasFigure.Icon(Dimension.Text(path), Dimension.Color("red")))
}
