package org.dr460nf1r3.dragoneye.core.chart.theme

import androidx.compose.ui.graphics.Color
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.ReducedValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat.ColorMode

/** The colours of a single value and the area around it. */
internal data class StatColors(
    val background: Color,
    val name: Color,
    val value: Color,
    val line: Color,
)

internal fun ChartColors.statColors(
    value: ReducedValue,
    mode: ColorMode,
): StatColors {
    val (container, onContainer) = containerOf(value.color)
    val mark = colorOf(value.color)
    return when (mode) {
        ColorMode.BACKGROUND -> {
            StatColors(background = container, name = onContainer, value = onContainer, line = onContainer)
        }

        ColorMode.VALUE -> {
            val text = if (value.color is ChartColor.Meaning) mark else text
            StatColors(background = Color.Transparent, name = quietText, value = text, line = mark)
        }

        ColorMode.NONE -> {
            StatColors(background = Color.Transparent, name = quietText, value = text, line = mark)
        }
    }
}
