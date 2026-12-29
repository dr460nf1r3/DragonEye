package org.dr460nf1r3.dragoneye.core.diagram.canvas

import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasElement
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Form
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Label
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasPlace
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasPlace.Side
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.diagram.fieldOf

private val LIMITS =
    Thresholds(Thresholds.Mode.ABSOLUTE, listOf(Thresholds.Step(null, "green"), Thresholds.Step(70.0, "red")))

internal fun tankFrame() =
    Frame(
        refId = "A",
        name = "",
        fields =
            listOf(
                fieldOf(
                    "level",
                    Column.Numbers(listOf(40.0, 72.0)),
                    FieldOptions(
                        unit = "percent",
                        color = FieldColor(mode = "thresholds", fixed = null),
                        thresholds = LIMITS,
                    ),
                ),
                fieldOf("flow", 3, -5),
                fieldOf("empty", null, null),
            ),
    )

internal fun shape(
    name: String,
    text: String = "",
    form: Form = Form.RECTANGLE,
) = CanvasElement(name, CanvasFigure.Shape(form, Label(Dimension.Text(text)))).placedAt(left = 0f, top = 0f)

internal fun metric(
    name: String,
    field: String,
) = CanvasElement(name, CanvasFigure.Metric(Label(Dimension.Text(fixed = "", field = field))))
    .placedAt(left = 0f, top = 0f)

internal fun CanvasElement.placedAt(
    left: Float,
    top: Float,
    width: Float = 100f,
    height: Float = 40f,
    rotation: Float = 0f,
) = copy(
    place =
        CanvasPlace(
            horizontal = Side(start = left, length = width),
            vertical = Side(start = top, length = height),
            rotation = rotation,
        ),
)
