package org.dr460nf1r3.dragoneye.core.chart.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.SeverityContainer
import org.dr460nf1r3.dragoneye.core.ui.status.colorOf
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf

private const val LUMINANCE_OFFSET = 0.05f

/** The colours of all marks. The dashboard only decides their meaning, and the theme has the colours. */
internal class ChartColors(
    private val scheme: ColorScheme,
) {
    private val palette = SeriesPalette(primary = scheme.primary, surface = scheme.surface)

    val text: Color = scheme.onSurface
    val quietText: Color = scheme.onSurfaceVariant
    val grid: Color = scheme.outlineVariant
    val track: Color = scheme.surfaceContainerHighest
    val surface: Color = scheme.surface

    fun colorOf(color: ChartColor): Color =
        when (color) {
            is ChartColor.Slot -> palette.series(color.index)
            is ChartColor.Hue -> palette.fixed(color.degrees)
            is ChartColor.Meaning -> colorOf(color.severity)
        }

    fun colorOf(severity: Severity): Color = scheme.colorOf(severity)

    /** The background of a value and the text on it. A value without a meaning is neutral. */
    fun containerOf(color: ChartColor): SeverityContainer =
        scheme.containerOf((color as? ChartColor.Meaning)?.severity ?: Severity.NEUTRAL)

    /** The text that has the most contrast on a mark. */
    fun textOn(mark: Color): Color =
        listOf(scheme.surface, scheme.onSurface, scheme.scrim).maxBy { contrast(first = it, second = mark) }
}

/** The contrast of two colours as the accessibility guidelines define it, from 1 to 21. */
internal fun contrast(
    first: Color,
    second: Color,
): Float {
    val (darker, lighter) = listOf(first.luminance(), second.luminance()).sorted()
    return (lighter + LUMINANCE_OFFSET) / (darker + LUMINANCE_OFFSET)
}

@Composable
internal fun rememberChartColors(): ChartColors {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme) { ChartColors(scheme) }
}
