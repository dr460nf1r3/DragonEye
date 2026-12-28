package org.dr460nf1r3.dragoneye.core.chart.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.format.RampStyle
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.SeverityContainer
import org.dr460nf1r3.dragoneye.core.ui.status.colorOf
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf
import org.dr460nf1r3.dragoneye.core.ui.theme.contrastRatio

private const val DARK_SURFACE = 0.5f
private const val MARK_CONTRAST = 3f
private const val TEXT_CONTRAST = 4.5f
private const val CELL_CONTRAST = 1.5f
private const val STEPS_TO_TEXT = 20
private const val OPAQUE = 100

/** The colours of all marks. The dashboard only decides their meaning, and the theme has the colours. */
internal class ChartColors(
    private val scheme: ColorScheme,
) {
    private val isDark = scheme.surface.luminance() < DARK_SURFACE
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
            is ChartColor.Ramp -> rampOf(color.style).colorAt(color.share).withContrast(MARK_CONTRAST)
            is ChartColor.Meaning -> colorOf(color.severity)
            ChartColor.Several -> quietText
        }

    /** The colours for areas that fill the panel, where a low value can be close to the background. */
    fun rampOf(
        style: RampStyle,
        faintest: Double = 0.0,
    ): ColorRamp = ColorRamp(style, isDark, faintest)

    /** If a cell with the colour is as visible as the lines of the grid, on a card and in full screen. */
    fun isVisibleCell(color: Color): Boolean =
        listOf(scheme.surface, scheme.surfaceContainerLow).all { background ->
            contrastRatio(first = color.compositeOver(background), second = background) >= CELL_CONTRAST
        }

    /** A colour that only tells series apart does not belong to a value, so its text is neutral. */
    fun textColorOf(color: ChartColor?): Color =
        when (color) {
            is ChartColor.Ramp -> rampOf(color.style).colorAt(color.share).withContrast(TEXT_CONTRAST)
            is ChartColor.Meaning -> colorOf(color)
            is ChartColor.Slot, is ChartColor.Hue, ChartColor.Several, null -> text
        }

    fun colorOf(severity: Severity): Color = scheme.colorOf(severity)

    /** The background of a value and the text on it. A value without a meaning is neutral. */
    fun containerOf(color: ChartColor): SeverityContainer =
        if (color is ChartColor.Ramp) {
            val background = rampOf(color.style).colorAt(color.share)
            SeverityContainer(color = background, onColor = strongestOn(background))
        } else {
            scheme.containerOf((color as? ChartColor.Meaning)?.severity ?: Severity.NEUTRAL)
        }

    /** The text that has the most contrast on a mark. */
    fun textOn(mark: Color): Color {
        val plain = strongerOn(mark = mark, first = scheme.surface, second = scheme.onSurface)
        val strong = strongerOn(mark = mark, first = plain, second = scheme.scrim)
        return if (contrastRatio(first = strong, second = mark) >= TEXT_CONTRAST) strong else strongestOn(mark)
    }

    private fun strongerOn(
        mark: Color,
        first: Color,
        second: Color,
    ): Color {
        val isFirst = contrastRatio(first = first, second = mark) >= contrastRatio(first = second, second = mark)
        return if (isFirst) first else second
    }

    /** The [mark] with the [opacity] in percent. Without a line it is not paler than a mark can be. */
    fun fillOf(
        mark: Color,
        opacity: Int,
        hasLine: Boolean,
    ): Color =
        (opacity.coerceIn(0..OPAQUE)..OPAQUE)
            .asSequence()
            .map { mark.copy(alpha = it.toFloat() / OPAQUE).compositeOver(scheme.surface) }
            .firstOrNull { hasLine || contrastRatio(first = it, second = scheme.surfaceContainerHigh) >= MARK_CONTRAST }
            ?: mark

    // The colours of the theme do not have enough contrast with the middle of a ramp or with a pale mark.
    fun strongestOn(background: Color): Color = strongerOn(mark = background, first = Color.Black, second = Color.White)

    private fun Color.withContrast(least: Float): Color =
        (0..STEPS_TO_TEXT)
            .asSequence()
            .map { step -> lerp(start = this, stop = scheme.onSurface, fraction = step.toFloat() / STEPS_TO_TEXT) }
            .firstOrNull { contrastRatio(first = it, second = scheme.surfaceContainerHigh) >= least }
            ?: scheme.onSurface
}

@Composable
internal fun rememberChartColors(): ChartColors {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme) { ChartColors(scheme) }
}
