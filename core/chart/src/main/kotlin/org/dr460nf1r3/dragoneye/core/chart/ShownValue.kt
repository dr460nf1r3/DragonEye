package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.data.hasName
import org.dr460nf1r3.dragoneye.core.chart.data.hasValue
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.data.reducedValues
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.panel.severity
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat.ColorMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelReading
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import java.util.Locale

/**
 * One value of a stat panel as [PanelChart] shows it. The [name] or the [text] is null if the panel does not show it,
 * and the [severity] if the value has no threshold.
 */
public data class ShownValue(
    val name: String?,
    val text: String?,
    val severity: Severity?,
)

/** The values of a stat panel for a place that cannot draw it. Another panel has none. */
public fun PanelReading.shownValues(locale: Locale = Locale.getDefault()): List<ShownValue> {
    val content = panel.content as? PanelContent.Stat ?: return emptyList()
    val values = reducedValues(panelFields(panel, data, Region(locale, zone)), content.reduce)
    val hasName = content.textMode.hasName(values.size, isNamed = false)
    return values.map { value ->
        ShownValue(
            name = value.name.takeIf { hasName },
            text = value.display.text.takeIf { content.textMode.hasValue() },
            severity = value.severity?.takeIf { content.colorMode != ColorMode.NONE },
        )
    }
}
