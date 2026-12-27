package org.dr460nf1r3.dragoneye.surface.widget

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.unit.ColorProvider
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

/** The colours of a widget and of the marks on it. */
internal data class WidgetTone(
    val container: ColorProvider,
    val content: ColorProvider,
    val marks: WidgetColors,
)

/** A widget with [severity] null has no current value, so it is grey and never green. */
@Composable
internal fun toneOf(severity: Severity?): WidgetTone {
    val context = LocalContext.current
    val colors = remember(context) { WidgetColors(context) }
    return WidgetTone(
        container = if (severity == null) GlanceTheme.colors.widgetBackground else colors.container(severity),
        content = if (severity == null) GlanceTheme.colors.onSurfaceVariant else colors.onContainer(severity),
        marks = colors,
    )
}
