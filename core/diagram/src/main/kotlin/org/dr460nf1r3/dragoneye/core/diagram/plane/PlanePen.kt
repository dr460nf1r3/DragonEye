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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColors
import org.dr460nf1r3.dragoneye.core.chart.mark.rememberMarkColors
import kotlin.math.ceil

// Two texts for each of the 200 nodes and the 200 edges that a graph usually has at most.
private const val KEPT_TEXTS = 1_024
private const val SMALLEST_TEXT = 8f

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
        val corner = place.toScreen(at)
        val factor = text.scale * place.view.scale / place.density
        withTransform({
            translate(left = corner.x, top = corner.y)
            scale(scaleX = factor, scaleY = factor, pivot = Offset.Zero)
        }) {
            val size = Size(width = layout.size.width.toFloat(), height = layout.size.height.toFloat())
            val start = Offset(x = -size.width / 2, y = 0f)
            if (area != Color.Unspecified) {
                val padding = AREA_PADDING * place.density / text.scale
                val box = Rect(start, size).inflate(padding)
                drawRoundRect(
                    color = area,
                    topLeft = box.topLeft,
                    size = box.size,
                    cornerRadius = CornerRadius(padding),
                )
            }
            drawText(layout, color, topLeft = start)
        }
    }

    private fun layoutOf(
        text: PlaneText,
        density: Float,
    ): TextLayoutResult =
        measurer.measure(
            text = text.text,
            style = style.merge(textAlign = text.align),
            overflow = TextOverflow.Ellipsis,
            maxLines = text.lines,
            constraints = Constraints(maxWidth = ceil(text.width * density / text.scale).toInt()),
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
