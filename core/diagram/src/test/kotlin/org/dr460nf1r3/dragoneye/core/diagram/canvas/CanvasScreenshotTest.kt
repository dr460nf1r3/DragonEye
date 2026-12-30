package org.dr460nf1r3.dragoneye.core.diagram.canvas

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Arrow
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Direction
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Point
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Style
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasElement
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasElement.Border
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasElement.Image
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasElement.Image.Fit
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Align
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Form
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Label
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Server
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension
import org.dr460nf1r3.dragoneye.core.diagram.CYLINDER
import org.dr460nf1r3.dragoneye.core.diagram.DiagramPictures
import org.dr460nf1r3.dragoneye.core.diagram.SMALL_PHONE
import org.dr460nf1r3.dragoneye.core.diagram.SampleFiles
import org.dr460nf1r3.dragoneye.core.diagram.dataOf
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

private const val DATABASE_ICON = "img/icons/unicons/database.svg"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class CanvasScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = SMALL_PHONE)
    fun card() = plant().small("canvas_card")

    @Test
    fun light() = plant().large("canvas_light")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = plant().large("canvas_dark", element = "Level")

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = plant().large("canvas_large_font", element = "Level")

    @Test
    @Config(qualifiers = WIDE)
    fun wide() = plant().large("canvas_wide")

    @Test
    @DocumentationImage
    @Config(qualifiers = WIDE_DARK)
    fun wideDark() = plant().large("canvas_wide_dark")

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun german() = plant().large("canvas_german", element = "Restart")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun list() = plant().list("canvas_list")

    @Test
    @Config(qualifiers = SMALL_PHONE)
    fun empty() = picturesOf(emptyList()).small("canvas_empty")

    @Test
    @Config(qualifiers = SMALL_PHONE)
    fun noValue() =
        picturesOf(
            listOf(
                metric(name = "a", field = "gone"),
                metric(name = "b", field = "empty").placedAt(left = 0f, top = 60f),
            ),
        ).small("canvas_no_value")

    @Test
    @Config(qualifiers = WIDE)
    fun images() {
        val elements =
            Fit.entries.mapIndexed { index, fit ->
                shape("$index", text = fit.name)
                    .placedAt(left = index * 170f, top = 20f, width = 150f, height = 90f)
                    .copy(
                        background = Dimension.Color("yellow"),
                        image = Image(Dimension.Text("img/plan.png"), fit),
                    )
            }
        val plan =
            shape("Plan")
                .placedAt(left = 0f, top = 130f, width = 830f, height = 200f)
                .copy(image = Image(Dimension.Text("img/plan.png"), Fit.TILE))
        val level = metric(name = "Level", field = "level").placedAt(left = 60f, top = 160f)
        val gone =
            shape("Gone")
                .placedAt(left = 0f, top = 350f, width = 200f, height = 60f)
                .copy(image = Image(Dimension.Text("//example.com/a.png")))
        picturesOf(elements + plan + level + gone).large("canvas_images")
    }

    @Test
    fun largest() {
        val elements =
            List(1_000) { index ->
                metric(name = "$index", field = "level")
                    .placedAt(left = index % 25 * 60f, top = index / 25 * 24f, width = 56f, height = 20f)
            }
        picturesOf(elements).large("canvas_largest")
    }

    private fun plant() = picturesOf(plantElements())

    private fun picturesOf(elements: List<CanvasElement>) =
        DiagramPictures(
            compose = compose,
            panel = panelOf(CanvasContent(elements), title = "Plant"),
            data = dataOf(tankFrame()),
            files = SampleFiles(mapOf(DATABASE_ICON to CYLINDER), mapOf("img/plan.png" to png(64, 64))),
        )
}

private fun plantElements(): List<CanvasElement> = flowElements() + partElements()

private fun flowElements(): List<CanvasElement> {
    val level = Dimension.Color(fixed = "grey", field = "level")
    val pipe =
        CanvasConnection(
            from = Point(x = 1f, y = 0f),
            to = Point(x = -1f, y = 0f),
            target = "Pump",
            color = Dimension.Color("blue"),
            width = Dimension.Scale(fixed = 3f),
            radius = Dimension.Scale(fixed = 20f),
            corners = listOf(Point(x = 0.5f, y = 0f), Point(x = 0.5f, y = 1f)),
        )
    val signal =
        CanvasConnection(
            from = Point(x = 0f, y = -1f),
            to = Point(x = 0f, y = 1f),
            target = "Rack",
            style = Style.DASHED,
        )
    val both = signal.copy(target = "Store", direction = Direction(Arrow.BOTH), color = Dimension.Color("orange"))
    return listOf(
        shape("Element 1", text = "Tank").placedAt(left = 20f, top = 20f, width = 160f, height = 160f).copy(
            background = Dimension.Color("blue"),
            border = Border(Dimension.Color("dark-green"), width = 4f, radius = 12f),
            connections = listOf(pipe),
        ),
        metric(name = "Level", field = "level")
            .placedAt(left = 220f, top = 20f, width = 180f, height = 60f)
            .copy(background = level),
        shape("Pump", text = "Pump", form = Form.ELLIPSE)
            .placedAt(left = 240f, top = 110f, width = 110f, height = 110f)
            .copy(
                background = Dimension.Color("#D9D9D9"),
                border = Border(Dimension.Color("red"), width = 3f),
                connections = listOf(signal, both),
            ),
        shape("Element 4", text = "Internet", form = Form.CLOUD)
            .placedAt(left = 440f, top = 20f, width = 180f, height = 110f)
            .copy(
                background = Dimension.Color("purple"),
            ),
        shape("Element 5", text = "Valve", form = Form.TRIANGLE)
            .placedAt(left = 440f, top = 150f, width = 110f, height = 90f)
            .copy(
                background = Dimension.Color("yellow"),
            ),
        shape("Element 6", text = "Filter", form = Form.PARALLELOGRAM)
            .placedAt(left = 570f, top = 150f, width = 130f, height = 60f)
            .copy(
                background = Dimension.Color("green"),
            ),
    )
}

private fun partElements(): List<CanvasElement> {
    val level = Dimension.Color(fixed = "grey", field = "level")
    return listOf(
        CanvasElement("Rack", Server(kind = Server.Kind.STACK, status = level, bulb = Dimension.Color("green")))
            .placedAt(left = 150f, top = 280f, width = 90f, height = 90f),
        CanvasElement(
            "Host",
            Server(kind = Server.Kind.SINGLE, status = Dimension.Color("transparent"), bulb = Dimension.Color("red")),
        ).placedAt(left = 40f, top = 280f, width = 90f, height = 90f),
        CanvasElement("Terminal", Server(kind = Server.Kind.TERMINAL, status = Dimension.Color("blue"), bulb = level))
            .placedAt(left = 40f, top = 380f, width = 90f, height = 90f),
        CanvasElement(
            "Store",
            Server(
                kind = Server.Kind.DATABASE,
                status = Dimension.Color("transparent"),
                bulb = Dimension.Color("green"),
            ),
        ).placedAt(left = 290f, top = 280f, width = 90f, height = 90f),
        CanvasElement("Icon", CanvasFigure.Icon(Dimension.Text(DATABASE_ICON), level))
            .placedAt(left = 170f, top = 390f, width = 70f, height = 70f),
        CanvasElement("Logo", CanvasFigure.Icon(Dimension.Text("https://images.example.com/logo.svg"), level))
            .placedAt(left = 440f, top = 270f, width = 160f, height = 60f),
        CanvasElement("Element 13", CanvasFigure.Button(Label(Dimension.Text("Restart"), size = 14f)))
            .placedAt(left = 440f, top = 350f, width = 120f, height = 40f),
        CanvasElement("Turbine", CanvasFigure.Other(typeName = "windTurbine", field = "level"))
            .placedAt(left = 620f, top = 270f, width = 90f, height = 120f),
        shape("Element 15", text = "Turned text")
            .placedAt(left = 570f, top = 430f, width = 120f, height = 30f, rotation = -30f),
        CanvasElement(
            name = "Note",
            figure =
                CanvasFigure.Shape(
                    Form.RECTANGLE,
                    Label(
                        text = Dimension.Text("A longer note that needs more than one line in its element"),
                        size = 12f,
                        horizontal = Align.START,
                        vertical = Align.START,
                    ),
                ),
        ).placedAt(left = 290f, top = 400f, width = 200f, height = 60f),
    )
}
