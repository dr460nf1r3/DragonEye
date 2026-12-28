package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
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

private const val COLOR = "color"
private const val WIDTH = "width"
private const val RIGHT = "right"
private const val BOTTOM = "bottom"
private const val BUTTON_TEXT = 14f
private const val DEFAULT_ICON = "img/icons/unicons/question-circle.svg"
private val AREA = Dimension.Color("#D9D9D9")

private val FORMS =
    mapOf(
        // The name that a rectangle had before Grafana 9.
        "text-box" to Form.RECTANGLE,
        "text" to Form.RECTANGLE,
        "rectangle" to Form.RECTANGLE,
        "ellipse" to Form.ELLIPSE,
        "triangle" to Form.TRIANGLE,
        "cloud" to Form.CLOUD,
        "parallelogram" to Form.PARALLELOGRAM,
    )
private val SERVERS =
    mapOf("Stack" to Server.Kind.STACK, "Database" to Server.Kind.DATABASE, "Terminal" to Server.Kind.TERMINAL)
private val ALIGNS =
    mapOf("left" to Align.START, "top" to Align.START, RIGHT to Align.END, BOTTOM to Align.END)
private val FITS =
    mapOf(
        "cover" to Image.Fit.COVER,
        "original" to Image.Fit.ORIGINAL,
        "tile" to Image.Fit.TILE,
        "fill" to Image.Fit.FILL,
    )
private val WHOLE_PANEL = CanvasPlace(Side(anchor = Anchor.BOTH), Side(anchor = Anchor.BOTH))
private val ANCHORS =
    mapOf(
        "center" to Anchor.CENTER,
        RIGHT to Anchor.END,
        BOTTOM to Anchor.END,
        "leftright" to Anchor.BOTH,
        "topbottom" to Anchor.BOTH,
        "scale" to Anchor.SCALE,
    )

internal fun canvasOf(options: JsonObject): CanvasContent =
    options.group("root").run {
        val frame = canvasElementOf(this).copy(place = WHOLE_PANEL)
        CanvasContent(
            elements = groups("elements").map(::canvasElementOf),
            frame = frame.takeIf { it.background != null || it.image != null || it.border.width > 0 },
        )
    }

/**
 * Ported from public/app/plugins/panel/canvas/migrations.ts of Grafana 13.4.0 (AGPL-3.0-only): an ellipse can have its
 * colours in its own options.
 */
internal fun canvasElementOf(element: JsonObject): CanvasElement {
    val config = element.group("config")
    val background = element.group("background")
    val border = element.group("border")
    val figure = figureOf(element.text("type").orEmpty(), config)
    val hasOwnForm = figure is CanvasFigure.Shape && figure.form != Form.RECTANGLE
    return CanvasElement(
        name = element.text("name").orEmpty(),
        figure = figure,
        place = placeOf(placement = element.group("placement"), constraint = element.group("constraint")),
        background = config.colorOf("backgroundColor") ?: background.colorOf(COLOR) ?: AREA.takeIf { hasOwnForm },
        image = background.textOf("image")?.let { Image(it, FITS[background.text("size")] ?: Image.Fit.CONTAIN) },
        border =
            Border(
                color = config.colorOf("borderColor") ?: border.colorOf(COLOR),
                width = border.length(WIDTH) ?: config.length(WIDTH) ?: 0f,
                radius = border.length("radius") ?: 0f,
            ),
        connections = element.groups("connections").map(::connectionOf),
    )
}

private fun figureOf(
    type: String,
    config: JsonObject,
): CanvasFigure {
    val form = FORMS[type]
    return if (form == null) valueFigureOf(type, config) else CanvasFigure.Shape(form, labelOf(config))
}

private fun valueFigureOf(
    type: String,
    config: JsonObject,
): CanvasFigure =
    when (type) {
        "metric-value" -> {
            CanvasFigure.Metric(labelOf(config))
        }

        "button" -> {
            CanvasFigure.Button(labelOf(config).run { copy(size = size ?: BUTTON_TEXT) })
        }

        "icon" -> {
            CanvasFigure.Icon(
                path = config.textOf("path") ?: Dimension.Text(DEFAULT_ICON),
                color = config.colorOf("fill") ?: AREA,
            )
        }

        "server" -> {
            serverOf(config)
        }

        else -> {
            CanvasFigure.Other(typeName = type, field = config.group("rpm").filledText("field"))
        }
    }

private fun serverOf(config: JsonObject) =
    Server(
        kind = SERVERS[config.text("type")] ?: Server.Kind.SINGLE,
        status = config.colorOf("statusColor") ?: Dimension.Color("transparent"),
        bulb = config.colorOf("bulbColor") ?: Dimension.Color("green"),
    )

private fun labelOf(config: JsonObject) =
    Label(
        text = config.textOf("text") ?: Dimension.Text(""),
        color = config.colorOf(COLOR),
        size = config.length("size"),
        horizontal = ALIGNS[config.text("align")] ?: Align.CENTER,
        vertical = ALIGNS[config.text("valign")] ?: Align.CENTER,
    )

private fun placeOf(
    placement: JsonObject,
    constraint: JsonObject,
) = CanvasPlace(
    horizontal =
        Side(
            anchor = ANCHORS[constraint.text("horizontal")] ?: Anchor.START,
            start = placement.length("left") ?: 0f,
            end = placement.length(RIGHT) ?: 0f,
            length = placement.length(WIDTH) ?: Side().length,
        ),
    vertical =
        Side(
            anchor = ANCHORS[constraint.text("vertical")] ?: Anchor.START,
            start = placement.length("top") ?: 0f,
            end = placement.length(BOTTOM) ?: 0f,
            length = placement.length("height") ?: Side().length,
        ),
    rotation = placement.length("rotation") ?: 0f,
)
