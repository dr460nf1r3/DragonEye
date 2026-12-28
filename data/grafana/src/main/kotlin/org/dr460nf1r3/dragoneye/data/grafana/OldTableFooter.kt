package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.fields.calculationOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules

/**
 * An old table has one footer for the whole panel, and a new one has a footer for each column.
 * Ported from `public/app/plugins/panel/table/migrations.ts` of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun FieldRules.withOldFooter(panel: JsonObject): FieldRules {
    val footer = panel.group("options").group("footer")
    val names = footer.texts("fields")
    val isRowCount = footer.flag("countRows") == true && footer.texts("reducer").firstOrNull() == "count"
    val calculations =
        if (isRowCount) {
            listOf(Calculation.Standard.COUNT_ALL)
        } else {
            footer.texts("reducer").mapNotNull(::calculationOf)
        }
    return when {
        footer.flag("show") != true -> {
            this
        }

        names.isEmpty() || isRowCount -> {
            val cell = defaults.cell ?: CellStyle()
            copy(defaults = defaults.copy(cell = cell.copy(footer = calculations)))
        }

        else -> {
            val options = FieldOptions(cell = CellStyle(footer = calculations))
            copy(overrides = overrides + names.map { FieldRules.Override(FieldRules.Matcher.ByName(it), options) })
        }
    }
}
