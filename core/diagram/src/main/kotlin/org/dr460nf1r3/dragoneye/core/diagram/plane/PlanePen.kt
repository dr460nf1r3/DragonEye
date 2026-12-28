package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColors
import org.dr460nf1r3.dragoneye.core.chart.mark.rememberMarkColors
import kotlin.math.ceil

// Two texts for each of the 200 nodes and the 200 edges that a graph usually has at most.
private const val KEPT_TEXTS = 1_024
private const val SMALLEST_TEXT = 8f
private const val LARGEST_TEXT = 100f

// The limit of Android for a text without a limit of its height is higher.
private const val WIDEST = 100_000
private val STEADY_WIDTH = 160.dp

/** The colours of the theme and the texts of a drawing. */
@Immutable
internal class PlanePen(
    val colors: MarkColors,
    private val measurer: TextMeasurer,
    private val style: TextStyle,
    private val fontScale: Float,
) {
    // All texts have the size of the theme when they are measured, and the drawing scales them.
    private val PlaneText.scale get() = size / style.fontSize.value

    private val TextAlign.shareBefore
        get() =
            when (this) {
                TextAlign.Left -> 0f
                TextAlign.Right -> 1f
                else -> 0.5f
            }

    /** Whether a text of this [size] is large enough to read in the [place]. A smaller one is not drawn. */
    fun isLegible(
        size: Float,
        place: PlanePlace,
    ): Boolean = size * place.view.scale >= SMALLEST_TEXT * fontScale * place.density

    /**
     * Draws the [text] below the point [at], which is over its middle. The letters have their size of the plane, so a
     * zoom only scales them and does not measure them again. The [area] behind the text gets its colour.
     */
    fun DrawScope.write(
        text: PlaneText,
        at: Offset,
        place: PlanePlace,
        color: Color,
        area: Color = Color.Unspecified,
    ) {
        if (text.text.isEmpty() || !isLegible(text.size, place)) return
        val layout = layoutOf(text, place.density)
        val left = at.x - layout.size.width * text.scale / place.density / 2
        drawText(
            layout = layout,
            corner = Offset(x = left, y = at.y),
            textScale = text.scale,
            place = place,
            color = color,
            area = area,
        )
    }

    /**
     * Writes the [text] into the [box], which is in units of the plane. [below] is the share of the space above it. A
     * bar stands for a text that is too small to read.
     */
    fun DrawScope.writeIn(
        text: PlaneText,
        box: Rect,
        below: Float,
        place: PlanePlace,
        color: Color,
        area: Color = Color.Unspecified,
    ) {
        if (text.text.isBlank()) return
        if (!isLegible(text.size, place)) {
            val size = Size(width = (text.text.length * text.size / 2).coerceAtMost(box.width), height = text.size / 2)
            val start = place.toScreen(box.cornerFor(size, text.align.shareBefore, below))
            drawRoundRect(
                color = color,
                topLeft = start,
                size = size * place.view.scale,
                cornerRadius = CornerRadius(size.height * place.view.scale / 2),
            )
            return
        }
        val layout = layoutOf(text, place.density)
        val size = layout.size.toSize() * (text.scale / place.density)
        val corner = box.cornerFor(size, text.align.shareBefore, below)
        drawText(layout = layout, corner = corner, textScale = text.scale, place = place, color = color, area = area)
    }

    /** The [text] in one line. It has the font size of Android and keeps it during a zoom. */
    fun Density.steady(
        text: String,
        size: Float,
    ): TextLayoutResult =
        measurer.measure(
            text = text,
            style = style,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            constraints = Constraints(maxWidth = STEADY_WIDTH.roundToPx()),
            density =
                Density(
                    density =
                        density * size.coerceIn(minimumValue = 1f, maximumValue = LARGEST_TEXT) / style.fontSize.value,
                    fontScale = fontScale,
                ),
        )

    private fun Rect.cornerFor(
        size: Size,
        before: Float,
        below: Float,
    ) = Offset(x = left + (width - size.width) * before, y = top + (height - size.height) * below)

    private fun DrawScope.drawText(
        layout: TextLayoutResult,
        corner: Offset,
        textScale: Float,
        place: PlanePlace,
        color: Color,
        area: Color,
    ) {
        val factor = textScale * place.view.scale / place.density
        withTransform({
            place.toScreen(corner).run { translate(left = x, top = y) }
            scale(scaleX = factor, scaleY = factor, pivot = Offset.Zero)
        }) {
            if (area != Color.Unspecified) {
                val padding = AREA_PADDING * place.density / textScale
                val size = Size(width = layout.size.width.toFloat(), height = layout.size.height.toFloat())
                val box = Rect(Offset.Zero, size).inflate(padding)
                drawRoundRect(
                    color = area,
                    topLeft = box.topLeft,
                    size = box.size,
                    cornerRadius = CornerRadius(padding),
                )
            }
            drawText(layout, color)
        }
    }

    private fun layoutOf(
        text: PlaneText,
        density: Float,
    ): TextLayoutResult {
        val width = ceil(text.width * density / text.scale).toInt()
        val layout = measured(text, width, density)
        val word = ceil(layout.multiParagraph.minIntrinsicWidth).toInt()
        return if (text.lines == PlaneText.ALL_LINES && word > width) measured(text, word, density) else layout
    }

    private fun measured(
        text: PlaneText,
        width: Int,
        density: Float,
    ) = measurer.measure(
        text = text.text,
        style = style.merge(textAlign = text.align),
        overflow = TextOverflow.Ellipsis,
        maxLines = text.lines,
        constraints = Constraints(maxWidth = width.coerceIn(minimumValue = 0, maximumValue = WIDEST)),
        density = Density(density, fontScale = 1f),
    )

    private companion object {
        const val AREA_PADDING = 3f
    }
}

@Composable
internal fun rememberPlanePen(): PlanePen {
    val colors = rememberMarkColors()
    val measurer = rememberTextMeasurer(KEPT_TEXTS)
    val style = MaterialTheme.typography.labelMedium.copy(lineHeight = TextUnit.Unspecified)
    val fontScale = LocalDensity.current.fontScale
    return remember(colors, measurer, style, fontScale) {
        PlanePen(colors = colors, measurer = measurer, style = style, fontScale = fontScale)
    }
}
