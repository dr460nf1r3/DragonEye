package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColors
import org.dr460nf1r3.dragoneye.core.chart.mark.rememberMarkColors
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private const val KEPT_TEXTS = 512
private const val FADED = 0.4f
private val BAR_HEIGHT = 24.dp
private val NARROWEST_TEXT = 20.dp
private val GAP = 0.5.dp
private val OUTLINE = 2.dp

/** Draws the rows of a flame graph. A row is only as high as Android wants it for the size of its text. */
@Immutable
internal class FlamePen(
    private val scene: FlameScene,
    private val look: FlameLook,
    private val colors: MarkColors,
    private val measurer: TextMeasurer,
    private val texts: BarText,
) {
    val rowHeight: Dp get() = texts.rowHeight

    fun DrawScope.draw(row: List<FlameBar>) {
        row.forEach { draw(it) }
    }

    private fun DrawScope.draw(bar: FlameBar) {
        val gap = GAP.toPx()
        val corner = Offset(x = bar.start + gap, y = gap)
        val size = Size(width = (bar.end - bar.start - 2 * gap).coerceAtLeast(gap), height = size.height - 2 * gap)
        if (bar.call == null) {
            drawRect(color = colors.markOf(MarkColor.Neutral), topLeft = corner, size = size)
            return
        }
        val mark = colors.markOf(scene.colorOf(call = bar.call, colors = look.colors, focus = look.focus))
        val isAboveFocus = look.focus != null && scene.profile.levels.run { get(bar.call) < get(look.focus) }
        val color = if (isAboveFocus) lerp(start = mark, stop = colors.surface, fraction = FADED) else mark
        drawRect(color = color, topLeft = corner, size = size)
        if (size.width >= NARROWEST_TEXT.toPx()) {
            val cost = scene.costOf(bar.call)
            val text = scene.texts.titleOf(cost)
            val side = texts.padding.toPx().coerceAtMost(size.width / 4)
            val layout =
                measurer.measure(
                    text = text,
                    style = texts.style,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    constraints = Constraints(maxWidth = (size.width - 2 * side).toInt()),
                )
            drawText(
                textLayoutResult = layout,
                color = colors.textOn(color, wanted = colors.text),
                topLeft = Offset(x = corner.x + side, y = (this.size.height - layout.size.height) / 2),
            )
        }
        if (bar.call == look.selected) {
            val line = OUTLINE.toPx()
            drawRect(
                color = colors.text,
                topLeft = corner + Offset(x = line / 2, y = line / 2),
                size = Size(width = (size.width - line).coerceAtLeast(line), height = size.height - line),
                style = Stroke(line),
            )
        }
    }
}

@Composable
internal fun rememberFlamePen(
    scene: FlameScene,
    look: FlameLook,
): FlamePen {
    val colors = rememberMarkColors()
    val measurer = rememberTextMeasurer(KEPT_TEXTS)
    val style = MaterialTheme.typography.labelMedium
    val spacing = MaterialTheme.spacing
    val text = with(LocalDensity.current) { style.lineHeight.toDp() }
    return remember(scene, look, colors, measurer, style, text) {
        FlamePen(
            scene = scene,
            look = look,
            colors = colors,
            measurer = measurer,
            texts =
                BarText(
                    style = style,
                    padding = spacing.lineGap,
                    rowHeight = (text + spacing.lineGap).coerceAtLeast(BAR_HEIGHT),
                ),
        )
    }
}
