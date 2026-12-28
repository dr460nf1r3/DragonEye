package org.dr460nf1r3.dragoneye.core.chart.data

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.chart.data.TableCell.Pill
import org.dr460nf1r3.dragoneye.core.chart.format.displayOf
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.theme.SERIES_COLORS
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

/**
 * A text can be a list with commas or a list of JSON. Equal texts have equal colours, unless the value has a meaning.
 * Ported from packages/grafana-ui/src/components/Table/TableNG/Cells/PillCell.tsx of Grafana 13.4.0 (Apache-2.0).
 */
internal fun PanelField.pillsOf(cell: CellValue): List<Pill> {
    val parts = if (cell is CellValue.Text) elementsOf(cell.value).map(CellValue::Text) else listOf(cell)
    return parts.filter { it != CellValue.Missing }.map { part ->
        val shown = display.show(part)
        Pill(
            text = shown.text,
            color =
                meaningOf(part, shown.severity)?.let { ChartColor.Meaning(it) }
                    ?: ChartColor.Slot(shown.text.hashCode().mod(SERIES_COLORS)),
        )
    }
}

// A text has no place between the thresholds, so only a mapping gives it a meaning.
private fun PanelField.meaningOf(
    part: CellValue,
    severity: Severity?,
): Severity? {
    val isMapped =
        part is CellValue.Number || options.mappings
            .orEmpty()
            .displayOf(part)
            ?.color != null
    return severity.takeIf { isMapped }
}

private fun elementsOf(text: String): List<String> =
    (if (text.startsWith("[")) jsonElements(text) else null)
        ?: text.split(",").map { it.trim() }.filter { it.isNotEmpty() }

private fun jsonElements(text: String): List<String>? =
    try {
        val elements = (Json.parseToJsonElement(text) as? JsonArray)?.filter { it != JsonNull }
        elements?.map { (it as? JsonPrimitive)?.content ?: it.toString() }
    } catch (_: SerializationException) {
        null
    }
