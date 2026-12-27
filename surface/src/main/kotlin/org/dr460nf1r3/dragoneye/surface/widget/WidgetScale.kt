package org.dr460nf1r3.dragoneye.surface.widget

import androidx.compose.material3.Typography
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.text.FontWeight
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import org.dr460nf1r3.dragoneye.core.ui.theme.Spacing

/** Glance has its own modifiers and text styles. This is the one place that takes them from the scales of the app. */
internal object WidgetScale {
    private val type = Typography()

    /** The width of a window does not matter, because a widget is always small. */
    val spacing = Spacing.Compact

    val markSize = 24.dp
    val smallMarkSize = 12.dp

    /** One row: the value and one word. */
    val row = DpSize(width = 110.dp, height = 48.dp)

    /** The title, the value, its parts and the time. */
    val card = DpSize(width = 180.dp, height = 110.dp)

    /** The same with more space for the value. */
    val largeCard = DpSize(width = 250.dp, height = 170.dp)

    fun hero(color: ColorProvider): TextStyle = styleOf(type.displayMedium, color, FontWeight.Bold)

    fun value(color: ColorProvider): TextStyle = styleOf(type.headlineSmall, color, FontWeight.Bold)

    fun title(color: ColorProvider): TextStyle = styleOf(type.titleSmall, color, FontWeight.Medium)

    fun label(color: ColorProvider): TextStyle = styleOf(type.bodySmall, color, FontWeight.Normal)

    private fun styleOf(
        style: androidx.compose.ui.text.TextStyle,
        color: ColorProvider,
        weight: FontWeight,
    ) = TextStyle(color = color, fontSize = style.fontSize, fontWeight = weight)
}
