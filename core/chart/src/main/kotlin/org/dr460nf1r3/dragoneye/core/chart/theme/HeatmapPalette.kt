package org.dr460nf1r3.dragoneye.core.chart.theme

import androidx.compose.ui.graphics.Color
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.format.RampStyle
import org.dr460nf1r3.dragoneye.core.chart.format.hueOf
import org.dr460nf1r3.dragoneye.core.chart.format.rampStyleOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import kotlin.math.pow

private const val STEPS_TO_VISIBLE = 50

// The limits of the editor of Grafana.
private const val FEWEST_COLORS = 2
private const val MOST_COLORS = 128
private const val DEFAULT_SCHEME = "Spectral"

/**
 * One colour for each step from the lowest to the highest count. The colours are those of the theme, and the dashboard
 * only gives the hues.
 * Ported from public/app/plugins/panel/heatmap/palettes.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun ChartColors.heatmapPalette(colors: HeatmapContent.Colors): List<Color> {
    val steps = colors.steps.coerceIn(minimumValue = FEWEST_COLORS, maximumValue = MOST_COLORS)
    val shares = List(steps) { it.toDouble() / (steps - 1) }
    val fill = colors.fill
    return if (fill == null) {
        val style = rampStyleOf(colors.scheme) ?: rampStyleOf(DEFAULT_SCHEME) ?: RampStyle.OneHue(null)
        firstVisible { faintest -> shares.map(rampOf(style, faintest)::colorAt) }
            .let { if (colors.isReversed) it.asReversed() else it }
    } else {
        val mark = hueOf(fill)?.let { colorOf(ChartColor.Hue(it)) } ?: quietText
        firstVisible { faintest ->
            shares.map { share ->
                val opacity = between(start = faintest, end = 1.0, share = share.pow(colors.exponent ?: 1.0))
                mark.copy(alpha = opacity.toFloat())
            }
        }
    }
}

// Grafana starts close to the background or with no colour at all, so that few values look like none.
private fun ChartColors.firstVisible(palette: (Double) -> List<Color>): List<Color> =
    (0..STEPS_TO_VISIBLE)
        .asSequence()
        .map { palette(it.toDouble() / STEPS_TO_VISIBLE) }
        .firstOrNull { it.all(::isVisibleCell) }
        ?: palette(1.0)
