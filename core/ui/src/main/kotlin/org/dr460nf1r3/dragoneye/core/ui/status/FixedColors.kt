package org.dr460nf1r3.dragoneye.core.ui.status

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.dr460nf1r3.dragoneye.core.ui.theme.ThemeContrast
import org.dr460nf1r3.dragoneye.core.ui.theme.contrast

private const val MIDDLE_LUMINANCE = 0.5f

/** The colours of one meaning that does not depend on the wallpaper. */
internal data class FixedColors(
    val mark: Color,
    val onMark: Color,
    val container: Color,
    val onContainer: Color,
)

/**
 * OK, INFO and WARNING are green, blue and amber with each wallpaper, and only their hue moves a little towards it. The
 * error colour of Material is already fixed, but with more contrast it loses its red on a dark surface.
 */
internal fun ColorScheme.colorsFor(severity: Severity): FixedColors =
    when (severity) {
        Severity.OK -> {
            fixed(light = LightGreen, dark = DarkGreen, strong = ContrastTones.Green)
        }

        Severity.INFO -> {
            fixed(light = LightBlue, dark = DarkBlue, strong = ContrastTones.Blue)
        }

        Severity.WARNING -> {
            fixed(light = LightAmber, dark = DarkAmber, strong = ContrastTones.Amber)
        }

        Severity.CRITICAL -> {
            strengthened(ContrastTones.Red) ?: errorColors
        }

        Severity.NEUTRAL -> {
            FixedColors(
                mark = outline,
                onMark = surface,
                container = surfaceContainerHighest,
                onContainer = onSurface,
            )
        }
    }

private val ColorScheme.isLight: Boolean get() = surface.luminance() > MIDDLE_LUMINANCE

private val ColorScheme.errorColors: FixedColors
    get() = FixedColors(mark = error, onMark = onError, container = errorContainer, onContainer = onErrorContainer)

private fun ColorScheme.fixed(
    light: FixedColors,
    dark: FixedColors,
    strong: ContrastTones,
): FixedColors = strengthened(strong) ?: (if (isLight) light else dark).harmonizedWith(primary)

private fun FixedColors.harmonizedWith(anchor: Color): FixedColors =
    FixedColors(
        mark = mark.harmonizedWith(anchor),
        onMark = onMark,
        container = container.harmonizedWith(anchor),
        onContainer = onContainer.harmonizedWith(anchor),
    )

/** Null for the standard contrast. With more contrast, a clear difference counts more than the harmony. */
private fun ColorScheme.strengthened(tones: ContrastTones): FixedColors? =
    when (contrast) {
        ThemeContrast.STANDARD -> null
        ThemeContrast.MEDIUM -> if (isLight) tones.lightMedium else tones.darkMedium
        ThemeContrast.HIGH -> if (isLight) tones.lightHigh else tones.darkHigh
    }

private val LightGreen =
    FixedColors(
        mark = Color(0xFF2B7A38),
        onMark = Color(0xFFFFFFFF),
        container = Color(0xFFB4F1B4),
        onContainer = Color(0xFF00531B),
    )

private val DarkGreen =
    FixedColors(
        mark = Color(0xFF7FD98A),
        onMark = Color(0xFF00390F),
        container = Color(0xFF00531B),
        onContainer = Color(0xFFB4F1B4),
    )

private val LightBlue =
    FixedColors(
        mark = Color(0xFF1B62A8),
        onMark = Color(0xFFFFFFFF),
        container = Color(0xFFCFE5FF),
        onContainer = Color(0xFF004A76),
    )

private val DarkBlue =
    FixedColors(
        mark = Color(0xFF8CC4FF),
        onMark = Color(0xFF003354),
        container = Color(0xFF004A76),
        onContainer = Color(0xFFCFE5FF),
    )

private val LightAmber =
    FixedColors(
        mark = Color(0xFFB06F00),
        onMark = Color(0xFFFFFFFF),
        container = Color(0xFFFFDEA6),
        onContainer = Color(0xFF5E4200),
    )

private val DarkAmber =
    FixedColors(
        mark = Color(0xFFFFC52E),
        onMark = Color(0xFF422C00),
        container = Color(0xFF5E4200),
        onContainer = Color(0xFFFFDEA6),
    )
