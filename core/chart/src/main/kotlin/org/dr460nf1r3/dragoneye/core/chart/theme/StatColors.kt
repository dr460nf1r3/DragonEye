package org.dr460nf1r3.dragoneye.core.chart.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.ReducedValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat.ColorMode
import org.dr460nf1r3.dragoneye.core.ui.status.SeverityContainer

private const val QUIET_SHARE = 0.55f
private const val GRADIENT_WIDTH = 0.577f

/** The colours of a single value and the area around it. The [background] has two colours if it is a gradient. */
internal data class StatColors(
    val background: List<Color>,
    val name: Color,
    val value: Color,
    val line: Color,
)

internal fun ChartColors.statColors(
    value: ReducedValue,
    mode: ColorMode,
): StatColors {
    val container = containerOf(value.color)
    val mark = colorOf(value.color)
    return when (mode) {
        ColorMode.BACKGROUND -> {
            filled(gradientOf(container), container.onColor)
        }

        ColorMode.BACKGROUND_SOLID -> {
            filled(listOf(container.color, container.color), container.onColor)
        }

        ColorMode.VALUE -> {
            val text = if (value.color is ChartColor.Meaning) mark else text
            StatColors(background = NO_BACKGROUND, name = quietText, value = text, line = mark)
        }

        ColorMode.NONE -> {
            StatColors(background = NO_BACKGROUND, name = quietText, value = text, line = mark)
        }
    }
}

private val NO_BACKGROUND = listOf(Color.Transparent, Color.Transparent)

private fun filled(
    background: List<Color>,
    text: Color,
) = StatColors(background = background, name = text, value = text, line = text)

/** The colours on their way to these ones, because a threshold change is not a jump. */
@Composable
internal fun StatColors.animated(): StatColors =
    StatColors(
        background = background.map { animated(it) },
        name = animated(name),
        value = animated(value),
        line = animated(line),
    )

@Composable
private fun animated(color: Color): Color {
    val shown by animateColorAsState(color, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "Stat")
    return shown
}

/** From a quiet colour to the one of the container. The text of the container is readable on both. */
internal fun ChartColors.gradientOf(container: SeverityContainer): List<Color> =
    listOf(lerp(start = container.color, stop = surface, fraction = QUIET_SHARE), container.color)

/** A gradient with an angle of 120 degrees, as in Grafana. */
internal fun Modifier.gradientBackground(colors: List<Color>): Modifier =
    drawBehind {
        val end = Offset(x = size.width, y = minOf(a = size.height, b = size.width * GRADIENT_WIDTH))
        drawRect(Brush.linearGradient(colors, start = Offset.Zero, end = end))
    }
