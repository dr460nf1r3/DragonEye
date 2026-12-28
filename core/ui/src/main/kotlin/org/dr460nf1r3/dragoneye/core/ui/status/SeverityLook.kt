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

/** The colour of a mark for the [severity]. It means the same in each theme and follows the contrast of the scheme. */
public fun ColorScheme.colorOf(severity: Severity): Color = colorsFor(severity).mark

internal fun ColorScheme.iconColorOn(severity: Severity): Color = colorsFor(severity).onMark

/** An area with a meaning, which can have a text on it. */
public fun ColorScheme.containerOf(severity: Severity): SeverityContainer =
    colorsFor(severity).let { SeverityContainer(color = it.container, onColor = it.onContainer) }
