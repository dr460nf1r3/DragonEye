package org.dr460nf1r3.dragoneye.core.diagram.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.style.TextAlign
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasElement.Image
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasElement.Image.Fit
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Align
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Form
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Label
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneText
import org.dr460nf1r3.dragoneye.core.diagram.plane.Strokes

// The size of the texts of a page of Grafana.
private const val PAGE_TEXT = 14f
private const val INSET = 0.1f
private const val LOCK_SPACE = 24f
private const val LOCK_SIZE = 14f
private const val DASH = 4f

/** What the drawing of an element needs in each frame, in units of the plane. */
internal data class ElementLook(
    val drawn: DrawnElement,
    val ground: Ground,
) {
    private val figure = drawn.element.figure
    private val label = figure.writing ?: Label()
    private val rect = drawn.rect
    private val lockSpace = LOCK_SPACE.coerceAtMost(rect.width / 2)
    val fit: Image.Fit = drawn.element.image?.fit ?: Image.Fit.CONTAIN

    val outline: Path =
        outlineOf(
            form = (figure as? CanvasFigure.Shape)?.form ?: Form.RECTANGLE,
            rect = rect,
            radius = drawn.element.border.radius,
        )
    val imageArea: Rect? = drawn.image?.run { placeOf(fit, size, rect) }

    /** The line around an element without its image. */
    val gap = Strokes(PathEffect.dashPathEffect(floatArrayOf(DASH, DASH)))

    /** The lock of a button. */
    val lock: Rect =
        run {
            val size = LOCK_SIZE.coerceAtMost(rect.height / 2)
            Rect(Offset(x = rect.left + lockSpace - size / 2, y = rect.center.y), size / 2)
        }

    /** The place of the text. */
    val box: Rect =
        when {
            figure is CanvasFigure.Button -> rect.copy(left = rect.left + lockSpace)
            figure is CanvasFigure.Shape && figure.form != Form.RECTANGLE -> rect.shrunk(INSET)
            else -> rect
        }
    val text: PlaneText =
        PlaneText(
            text = drawn.text,
            size = label.size ?: PAGE_TEXT,
            width = box.width,
            lines = PlaneText.ALL_LINES,
            align = label.horizontal.textAlign,
        )

    /** The share of the space above the text. */
    val above: Float = (if (figure is CanvasFigure.Button) Align.CENTER else label.vertical).share
}

internal val Align.textAlign: TextAlign
    get() =
        when (this) {
            Align.START -> TextAlign.Left
            Align.CENTER -> TextAlign.Center
            Align.END -> TextAlign.Right
        }

internal val Align.share: Float
    get() =
        when (this) {
            Align.START -> 0f
            Align.CENTER -> 0.5f
            Align.END -> 1f
        }

internal fun Rect.shrunk(share: Float) =
    Rect(
        left = left + width * share,
        top = top + height * share,
        right = right - width * share,
        bottom = bottom - height * share,
    )
