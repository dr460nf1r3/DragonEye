package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.unit.toSize
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColors
import org.dr460nf1r3.dragoneye.core.chart.mark.rememberMarkColors
import kotlin.math.ceil

// Two texts for each of the 200 nodes and the 200 edges that a graph usually has at most.
private const val KEPT_TEXTS = 1_024
private const val KEPT_COLORS = 4_096
private const val LARGEST_TEXT = 100f

// The limit of Android for a text without a limit of its height is higher.
private const val WIDEST = 100_000
private const val STEADY_WIDTH = 160f

/**
 * The colours of the theme and the texts of a drawing. It keeps what it measured and calculated, because a pan draws
 * the same elements in each frame.
 */
@Stable
internal class PlanePen(
    val colors: MarkColors,
    private val measurer: TextMeasurer,
    private val style: TextStyle,
    private val screen: Density,
) {
    /** The last images of a scene. They can be for another view than the one that is on the screen. */
    var images: List<PlaneImage> by mutableStateOf(emptyList())

    /** The lines without gaps. */
    val strokes: Strokes = Strokes()

    private val density = screen.density
    private val layouts = Kept(KEPT_TEXTS, ::layoutOf)
    private val steadyLayouts = Kept(KEPT_TEXTS, ::steadyLayoutOf)
    private val blends =
        Kept<Pair<Color, Color>, Brush>(KEPT_COLORS) { (first, last) ->
            Brush.linearGradient(listOf(first, last), start = Offset.Zero, end = Offset(x = 1f, y = 0f))
        }
    private val marks = Kept<MarkColor, Color>(KEPT_COLORS) { colors.markOf(it) }

    // All texts have the size of the theme when they are measured, and the drawing scales them.
    private val PlaneText.scale get() = size / style.fontSize.value

    private val TextAlign.shareBefore
        get() =
            when (this) {
                TextAlign.Left -> 0f
                TextAlign.Right -> 1f
                else -> 0.5f
            }

    /** A brush from the [first] to the [last] colour, whose way is from 0 to 1 on the horizontal axis. */
    fun blendOf(
        first: Color,
        last: Color,
    ): Brush = blends[first to last]

    /** A line or a small area in this [color]. */
    fun markOf(color: MarkColor): Color = marks[color]

    /** Whether a text of this [size] is large enough to read in the [place]. A smaller one is not drawn. */
    fun isLegible(
        size: Float,
        place: PlanePlace,
    ): Boolean = place.isLegible(size, screen.fontScale)

    /**
     * Draws the [placed] text on the plane. The letters have their size of the plane, so a zoom only scales them and
     * does not measure them again. The [area] behind the text gets its colour.
     */
    fun DrawScope.write(
        placed: PlacedText,
        place: PlanePlace,
        color: Color,
        area: Color = Color.Unspecified,
    ) {
        val text = placed.text
        if (text.text.isEmpty() || !isLegible(text.size, place)) return
        val layout = layouts[text]
        val left = placed.at.x - layout.size.width * text.scale / place.density / 2
        drawText(
            layout = layout,
            corner = Offset(x = left, y = placed.at.y),
            factor = text.scale / place.density,
            color = color,
            area = area,
        )
    }

    /**
     * Writes the [text] into the [box] on the plane. [below] is the share of the space above it. A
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
            drawRoundRect(
                color = color,
                topLeft = box.cornerFor(size, text.align.shareBefore, below),
                size = size,
                cornerRadius = CornerRadius(size.height / 2),
            )
            return
        }
        val layout = layouts[text]
        val factor = text.scale / place.density
        val corner = box.cornerFor(layout.size.toSize() * factor, text.align.shareBefore, below)
        drawText(layout = layout, corner = corner, factor = factor, color = color, area = area)
    }

    /** The [text] in one line. It has the font size of Android and keeps it during a zoom. */
    fun steady(
        text: String,
        size: Float,
    ): TextLayoutResult = steadyLayouts[PlaneText(text, size, width = STEADY_WIDTH)]

    private fun Rect.cornerFor(
        size: Size,
        before: Float,
        below: Float,
    ) = Offset(x = left + (width - size.width) * before, y = top + (height - size.height) * below)

    private fun DrawScope.drawText(
        layout: TextLayoutResult,
        corner: Offset,
        factor: Float,
        color: Color,
        area: Color,
    ) {
        withTransform({
            translate(left = corner.x, top = corner.y)
            scale(scaleX = factor, scaleY = factor, pivot = Offset.Zero)
        }) {
            if (area != Color.Unspecified) {
                val padding = AREA_PADDING / factor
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

    private fun steadyLayoutOf(text: PlaneText): TextLayoutResult =
        measurer.measure(
            text = text.text,
            style = style,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            constraints = Constraints(maxWidth = ceil(text.width * density).toInt()),
            density =
                Density(
                    density =
                        density * text.size.coerceIn(minimumValue = 1f, maximumValue = LARGEST_TEXT) /
                            style.fontSize.value,
                    fontScale = screen.fontScale,
                ),
        )

    private fun layoutOf(text: PlaneText): TextLayoutResult {
        val width = ceil(text.width * density / text.scale).toInt()
        val layout = measured(text, width)
        val word = ceil(layout.multiParagraph.minIntrinsicWidth).toInt()
        return if (text.lines == PlaneText.ALL_LINES && word > width) measured(text, word) else layout
    }

    private fun measured(
        text: PlaneText,
        width: Int,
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
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val style = MaterialTheme.typography.labelMedium.copy(lineHeight = TextUnit.Unspecified)
    val screen = LocalDensity.current
    return remember(colors, measurer, style, screen) {
        PlanePen(colors = colors, measurer = measurer, style = style, screen = screen)
    }
}
