package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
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

/** Prepares the rows of one [view]. A row is only as high as Android wants it for the size of its text. */
@Immutable
internal class FlamePen(
    private val view: FlameView,
    private val mode: FlameColors,
    private val colors: MarkColors,
    private val measurer: TextMeasurer,
    private val texts: BarText,
) {
    val rowHeight: Dp get() = texts.rowHeight

    fun CacheDrawScope.drawn(row: List<FlameBar>): List<DrawnBar> = row.map { drawn(it) }

    private fun CacheDrawScope.drawn(bar: FlameBar): DrawnBar {
        val gap = GAP.toPx()
        val end = maxOf(a = bar.end - gap, b = bar.start + 2 * gap)
        val area = Rect(left = bar.start + gap, top = gap, right = end, bottom = size.height - gap)
        if (bar.call == null) return DrawnBar(area, colors.markOf(MarkColor.Neutral))
        val color = colorOf(bar.call)
        return DrawnBar(
            area = area,
            color = color,
            label = if (area.width >= NARROWEST_TEXT.toPx()) label(bar.call, area, color) else null,
            outline = if (bar.call == view.selected) DrawnBar.Outline(colors.text, Stroke(OUTLINE.toPx())) else null,
        )
    }

    private fun colorOf(call: Int): Color {
        val mark = colors.markOf(view.scene.colorOf(call = call, colors = mode, focus = view.focus))
        val isAboveFocus =
            view.focus != null &&
                view.scene.profile.levels
                    .run { get(call) < get(view.focus) }
        return if (isAboveFocus) lerp(start = mark, stop = colors.surface, fraction = FADED) else mark
    }

    private fun CacheDrawScope.label(
        call: Int,
        area: Rect,
        color: Color,
    ): DrawnBar.Label {
        val scene = view.scene
        val side = texts.padding.toPx().coerceAtMost(area.width / 4)
        val layout =
            measurer.measure(
                text = scene.texts.titleOf(scene.costOf(call)),
                style = texts.style,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
                constraints = Constraints(maxWidth = (area.width - 2 * side).toInt()),
            )
        return DrawnBar.Label(
            text = layout,
            corner = Offset(x = area.left + side, y = (size.height - layout.size.height) / 2),
            color = colors.textOn(color, wanted = colors.text),
        )
    }
}

@Composable
internal fun rememberFlamePen(
    view: FlameView,
    mode: FlameColors,
): FlamePen {
    val colors = rememberMarkColors()
    val measurer = rememberTextMeasurer(KEPT_TEXTS)
    val style = MaterialTheme.typography.labelMedium
    val spacing = MaterialTheme.spacing
    val text = with(LocalDensity.current) { style.lineHeight.toDp() }
    return remember(view, mode, colors, measurer, style, text) {
        FlamePen(
            view = view,
            mode = mode,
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
