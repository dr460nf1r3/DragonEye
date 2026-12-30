package org.dr460nf1r3.dragoneye.wear.tile

import android.app.UiModeManager
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.wear.protolayout.material3.ColorScheme
import androidx.wear.protolayout.material3.dynamicColorScheme
import androidx.wear.protolayout.types.LayoutColor
import androidx.wear.protolayout.types.argb
import org.dr460nf1r3.dragoneye.core.look.SeverityColors
import org.dr460nf1r3.dragoneye.core.look.SeverityPalette
import org.dr460nf1r3.dragoneye.core.look.ThemeContrast

internal val Color.forLayout: LayoutColor get() = toArgb().argb

private val LayoutColor.color: Color get() = Color(staticArgb)

/** For the complication, which has no scope with a colour scheme. */
internal fun Context.severityPalette(): SeverityPalette = dynamicColorScheme(this).toPalette(this)

/** The same colours as in the app of the watch. */
internal fun ColorScheme.toPalette(context: Context): SeverityPalette =
    SeverityPalette(
        isLight = false,
        contrast = ThemeContrast.fromSystem(context.getSystemService(UiModeManager::class.java).contrast),
        anchor = primary.color,
        area = primaryContainer.color,
        neutral =
            SeverityColors(
                mark = outline.color,
                onMark = background.color,
                container = surfaceContainerHigh.color,
                onContainer = onSurface.color,
            ),
        error =
            SeverityColors(
                mark = error.color,
                onMark = onError.color,
                container = errorContainer.color,
                onContainer = onErrorContainer.color,
            ),
    )
