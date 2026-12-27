package org.dr460nf1r3.dragoneye.core.ui.status

import androidx.annotation.DrawableRes
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toPath
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import org.dr460nf1r3.dragoneye.core.ui.R

// A small mark has no icon, so no two of these shapes can look the same at 10 dp.
internal val Severity.polygon: RoundedPolygon
    get() =
        when (this) {
            Severity.OK -> MaterialShapes.Circle
            Severity.INFO -> MaterialShapes.Square
            Severity.WARNING -> MaterialShapes.Triangle
            Severity.CRITICAL -> MaterialShapes.Diamond
            Severity.NEUTRAL -> MaterialShapes.ClamShell
        }

/** The shape of [StatusMark] without its icon and motion, for a drawing that is too small for them. */
public fun Severity.outline(size: Size): Path =
    Morph(start = polygon, end = polygon).toPath(progress = 1f).scaledTo(size)

@get:DrawableRes
internal val Severity.icon: Int
    get() =
        when (this) {
            Severity.OK -> R.drawable.ui_check
            Severity.INFO -> R.drawable.ui_info
            Severity.WARNING -> R.drawable.ui_exclamation
            Severity.CRITICAL -> R.drawable.ui_close
            Severity.NEUTRAL -> R.drawable.ui_minus
        }

/**
 * The colour of a mark for the [severity]. OK, INFO and WARNING are green, blue and amber with each wallpaper, and only
 * their hue moves a little towards it. The error colour of Material is already fixed.
 */
public fun ColorScheme.colorOf(severity: Severity): Color =
    when (severity) {
        Severity.OK -> okColors.mark
        Severity.INFO -> infoColors.mark
        Severity.WARNING -> warningColors.mark
        Severity.CRITICAL -> error
        Severity.NEUTRAL -> outline
    }

internal fun ColorScheme.iconColorOn(severity: Severity): Color =
    when (severity) {
        Severity.OK -> okColors.onMark
        Severity.INFO -> infoColors.onMark
        Severity.WARNING -> warningColors.onMark
        Severity.CRITICAL -> onError
        Severity.NEUTRAL -> surface
    }

/** An area with a meaning, which can have a text on it. */
public fun ColorScheme.containerOf(severity: Severity): SeverityContainer =
    when (severity) {
        Severity.OK -> okColors.toContainer()
        Severity.INFO -> infoColors.toContainer()
        Severity.WARNING -> warningColors.toContainer()
        Severity.CRITICAL -> SeverityContainer(color = errorContainer, onColor = onErrorContainer)
        Severity.NEUTRAL -> SeverityContainer(color = surfaceContainerHighest, onColor = onSurface)
    }

private fun FixedColors.toContainer(): SeverityContainer = SeverityContainer(color = container, onColor = onContainer)
