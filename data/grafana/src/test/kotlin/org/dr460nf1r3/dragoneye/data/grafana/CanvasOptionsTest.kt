package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Arrow
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Direction
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Point
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Style
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasElement
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasElement.Border
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasElement.Image
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Align
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Form
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Label
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Server
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasPlace
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasPlace.Anchor
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasPlace.Side
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Some cases are ported from public/app/plugins/panel/canvas/migrations.test.ts of Grafana 13.4.0 (AGPL-3.0-only). */
class CanvasOptionsTest {
    @Test
    fun `reads the place, the colours and the text of an element`() {
        val element =
            """
            {"name": "Level", "type": "metric-value",
              "constraint": {"horizontal": "right", "vertical": "scale"},
              "placement": {"right": 20, "width": 180, "top": 10, "bottom": 30, "rotation": 45},
              "background": {"color": {"field": "level", "fixed": "#D9D9D9"}, "image": {"mode": "fixed", "fixed": "img/bg/p0.png"}, "size": "cover"},
              "border": {"color": {"fixed": "red"}, "width": 2, "radius": 8},
              "config": {"text": {"mode": "field", "field": "level", "fixed": ""}, "color": {"fixed": "#000000"},
                "align": "left", "valign": "bottom", "size": 24}}
            """.trimIndent()

        val label =
            Label(
                text = Dimension.Text(fixed = "", field = "level"),
                color = Dimension.Color("#000000"),
                size = 24f,
                horizontal = Align.START,
                vertical = Align.END,
            )
        assertEquals(
            CanvasElement(
                name = "Level",
                figure = CanvasFigure.Metric(label),
                place =
                    CanvasPlace(
                        horizontal = Side(Anchor.END, end = 20f, length = 180f),
                        vertical = Side(Anchor.SCALE, start = 10f, end = 30f),
                        rotation = 45f,
                    ),
                background = Dimension.Color(fixed = "#D9D9D9", field = "level"),
                image = Image(Dimension.Text("img/bg/p0.png"), Image.Fit.COVER),
                border = Border(Dimension.Color("red"), width = 2f, radius = 8f),
            ),
            elementOf(element),
        )
    }

    @Test
    fun `an element without options has the place and the texts of Grafana`() {
        val figures =
            listOf("ellipse", "text", "button", "icon", "server", "droneTop").associateWith {
                elementOf("""{"type": "$it"}""")
            }

        val area = Dimension.Color("#D9D9D9")
        val expected =
            mapOf(
                "ellipse" to CanvasElement("", CanvasFigure.Shape(Form.ELLIPSE, Label()), background = area),
                "text" to CanvasElement("", CanvasFigure.Shape(Form.RECTANGLE, Label())),
                "button" to CanvasElement("", CanvasFigure.Button(Label(size = 14f))),
                "icon" to
                    CanvasElement(
                        "",
                        CanvasFigure.Icon(Dimension.Text("img/icons/unicons/question-circle.svg"), area),
                    ),
                "server" to
                    CanvasElement(
                        "",
                        Server(
                            kind = Server.Kind.SINGLE,
                            status = Dimension.Color("transparent"),
                            bulb = Dimension.Color("green"),
                        ),
                    ),
                "droneTop" to CanvasElement("", CanvasFigure.Other("droneTop")),
            )
        assertEquals(expected, figures)
        assertEquals(CanvasPlace(Side(length = 100f), Side(length = 100f)), figures.values.first().place)
    }

    @Test
    fun `a text only reads its field if its mode says so`() {
        val fixed = elementOf("""{"type": "text", "config": {"text": {"fixed": "Tank", "field": "level"}}}""")

        assertEquals(CanvasFigure.Shape(Form.RECTANGLE, Label(Dimension.Text("Tank"))), fixed.figure)
    }

    @Test
    fun `reads the line to another element`() {
        val connection =
            """
            {"source": {"x": 1, "y": 0}, "target": {"x": -1, "y": 0.5}, "targetName": "Pump", "path": "straight",
              "color": {"fixed": "blue"}, "size": {"fixed": 4, "min": 1, "max": 10, "field": "flow"},
              "radius": {"fixed": 20, "min": 0, "max": 60}, "lineStyle": {"style": "dashed", "animate": true},
              "direction": {"mode": "field", "field": "flow", "fixed": "forward"},
              "vertices": [{"x": 0.5, "y": 0}, {"x": 0.5, "y": 1}],
              "sourceOriginal": {"x": 100, "y": 50}, "targetOriginal": {"x": 300, "y": 80}}
            """.trimIndent()

        assertEquals(
            CanvasConnection(
                from = Point(x = 1f, y = 0f),
                to = Point(x = -1f, y = 0.5f),
                target = "Pump",
                color = Dimension.Color("blue"),
                width = Dimension.Scale(fixed = 4f, min = 1f, max = 10f, field = "flow"),
                radius = Dimension.Scale(fixed = 20f, min = 0f, max = 60f),
                direction = Direction(Arrow.FORWARD, field = "flow"),
                style = Style.DASHED,
                corners = listOf(Point(x = 0.5f, y = 0f), Point(x = 0.5f, y = 1f)),
                firstFrom = Point(x = 100f, y = 50f),
                firstTo = Point(x = 300f, y = 80f),
            ),
            connectionOf(connection),
        )
    }

    @Test
    fun `an old rectangle is still a rectangle`() {
        assertEquals(CanvasFigure.Shape(Form.RECTANGLE, Label()), elementOf("""{"type": "text-box"}""").figure)
    }

    @Test
    fun `an old ellipse has its colours in its own options`() {
        val old =
            """
            {"type": "ellipse", "background": {}, "border": {}, "config": {"backgroundColor": {"fixed": "red"},
              "borderColor": {"fixed": "blue"}, "width": 2}}
            """.trimIndent()

        val ellipse = elementOf(old)

        assertEquals(Dimension.Color("red"), ellipse.background)
        assertEquals(Border(Dimension.Color("blue"), width = 2f), ellipse.border)
    }

    @Test
    fun `an old line has its direction and its colour as a text`() {
        val line = connectionOf("""{"direction": "reverse", "color": "red", "size": 3}""")

        assertEquals(Direction(Arrow.REVERSE), line.direction)
        assertEquals(Dimension.Color("red"), line.color)
        assertEquals(Dimension.Scale(fixed = 2f, min = 1f, max = 10f), line.width)
        assertEquals(Direction(Arrow.FORWARD), connectionOf("{}").direction)
    }

    @Test
    fun `the whole panel can have a background`() {
        val root = """{"root": {"type": "frame", "background": {"image": {"fixed": "img/plan.png"}}, "elements": []}}"""

        val frame = (contentOf(type = "canvas", options = root) as CanvasContent).frame

        assertEquals(Image(Dimension.Text("img/plan.png")), frame?.image)
        assertEquals(Side(anchor = Anchor.BOTH), frame?.run { place.horizontal })
        assertNull((contentOf(type = "canvas", options = "{}") as CanvasContent).frame)
    }

    private fun elementOf(element: String): CanvasElement {
        val content = contentOf(type = "canvas", options = """{"root": {"type": "frame", "elements": [$element]}}""")
        return (content as CanvasContent).elements.single()
    }

    private fun connectionOf(connection: String) =
        elementOf("""{"type": "text", "connections": [$connection]}""").connections.single()
}
