package org.dr460nf1r3.dragoneye.core.chart.mark

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.ui.theme.contrastRatio

private const val TEXT_CONTRAST = 4.5f

// One of them is readable on each colour, which the text of the theme is not.
private val EXTREMES = listOf(Color.Black, Color.White)

/** The colours of the theme for a drawing in another module. */
@Immutable
public class MarkColors(
    scheme: ColorScheme,
) {
    private val colors = ChartColors(scheme)

    public val text: Color = scheme.onSurface
    public val quietText: Color = scheme.onSurfaceVariant
    public val surface: Color = scheme.surface
    public val line: Color = scheme.outline
    public val quietLine: Color = scheme.outlineVariant

    /** An area below the marks, for example the countries of a map. */
    public val ground: Color = scheme.surfaceContainerHigh
    public val selection: Color = scheme.primary

    /** An area that has more weight than the ones around it. */
    public val highlight: Color = scheme.primaryContainer

    /** A line or a small area. It has a contrast of at least 3:1 with the surface. */
    public fun markOf(color: MarkColor): Color = colors.colorOf(color.reason)

    /** An area that has text on it. */
    public fun areaOf(color: MarkColor): Color =
        when (color.reason) {
            is ChartColor.Slot, is ChartColor.Hue -> colors.colorOf(color.reason)
            is ChartColor.Ramp, is ChartColor.Meaning -> colors.containerOf(color.reason).color
        }

    /** The colour for a [share] of the way from the lowest to the highest value. */
    public fun areaOf(
        ramp: MarkRamp,
        share: Float,
    ): Color = colors.rampOf(ramp.style).colorAt(share.toDouble())

    /** The [wanted] colour if it is readable on the [area], or else black or white. */
    public fun textOn(
        area: Color,
        wanted: Color,
    ): Color =
        if (contrastRatio(first = wanted, second = area) >= TEXT_CONTRAST) {
            wanted
        } else {
            EXTREMES.maxBy { contrastRatio(first = it, second = area) }
        }
}

@Composable
public fun rememberMarkColors(): MarkColors {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme) { MarkColors(scheme) }
}
