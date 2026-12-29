package org.dr460nf1r3.dragoneye.core.look

import androidx.compose.ui.graphics.Color

/**
 * The colours of each [Severity]. The phone and the watch have a colour scheme of a different Material library, and
 * each of them gives the roles that depend on it.
 *
 * OK, INFO and WARNING are green, blue and amber with each wallpaper, and only their hue moves a little: a mark towards
 * the [anchor], the primary colour, and a container towards the [area], the primary container. A theme can have amber
 * in these two roles, so WARNING keeps a distance to them.
 *
 * The [error] colour of Material is already fixed, but with more contrast it loses its red on a dark surface.
 */
public class SeverityPalette(
    private val isLight: Boolean,
    private val contrast: ThemeContrast,
    private val anchor: Color,
    private val area: Color,
    private val error: SeverityColors,
    private val neutral: SeverityColors,
) {
    public fun colorsFor(severity: Severity): SeverityColors =
        when (severity) {
            Severity.OK -> {
                fixed(light = LightGreen, dark = DarkGreen, strong = ContrastTones.Green)
            }

            Severity.INFO -> {
                fixed(light = LightBlue, dark = DarkBlue, strong = ContrastTones.Blue)
            }

            Severity.WARNING -> {
                fixed(light = LightAmber, dark = DarkAmber, strong = ContrastTones.Amber).keptApartFrom(anchor, area)
            }

            Severity.CRITICAL -> {
                strengthened(ContrastTones.Red) ?: error
            }

            Severity.NEUTRAL -> {
                neutral
            }
        }

    private fun fixed(
        light: SeverityColors,
        dark: SeverityColors,
        strong: ContrastTones,
    ): SeverityColors = strengthened(strong) ?: (if (isLight) light else dark).harmonizedWith(anchor, area)

    // With more contrast, a clear difference counts more than the harmony.
    private fun strengthened(tones: ContrastTones): SeverityColors? =
        when (contrast) {
            ThemeContrast.STANDARD -> null
            ThemeContrast.MEDIUM -> if (isLight) tones.lightMedium else tones.darkMedium
            ThemeContrast.HIGH -> if (isLight) tones.lightHigh else tones.darkHigh
        }
}
