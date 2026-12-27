package org.dr460nf1r3.dragoneye.core.ui.status

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

private const val MIDDLE_LUMINANCE = 0.5f

/** The colours of one meaning that does not depend on the wallpaper. */
internal data class FixedColors(
    val mark: Color,
    val onMark: Color,
    val container: Color,
    val onContainer: Color,
)

internal val ColorScheme.okColors: FixedColors
    get() = fixed(light = LightGreen, dark = DarkGreen)

internal val ColorScheme.infoColors: FixedColors
    get() = fixed(light = LightBlue, dark = DarkBlue)

internal val ColorScheme.warningColors: FixedColors
    get() = fixed(light = LightAmber, dark = DarkAmber)

private fun ColorScheme.fixed(
    light: FixedColors,
    dark: FixedColors,
): FixedColors {
    val colors = if (surface.luminance() > MIDDLE_LUMINANCE) light else dark
    return FixedColors(
        mark = colors.mark.harmonizedWith(primary),
        onMark = colors.onMark,
        container = colors.container.harmonizedWith(primary),
        onContainer = colors.onContainer.harmonizedWith(primary),
    )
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
