package org.dr460nf1r3.dragoneye.core.dashboard.logs

import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.logs.LogLevel
import org.dr460nf1r3.dragoneye.core.logs.line.logLevelOf

/**
 * The levels as pills in the colours of the other log lines of the app. The mappings and the cell type of the field or
 * of the [defaults] stay.
 * Ported from public/app/plugins/panel/logstable/fields/defaultLogLevelColumnConfig.ts of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
internal fun Field.withLevelColors(defaults: FieldOptions): Field {
    val names = (column as? Column.Texts)?.values.orEmpty()
    val look = options.cell?.look ?: defaults.cell?.look ?: Look.Plain
    val mappings = (options.mappings ?: defaults.mappings).orEmpty().ifEmpty { names.toMappings() }
    val cell = if (look == Look.Plain) (options.cell ?: CellStyle()).copy(look = Look.Pill) else options.cell
    return copy(options = options.copy(mappings = mappings, cell = cell))
}

private fun List<String?>.toMappings(): List<ValueMapping> =
    filterNotNullTo(mutableSetOf()).mapNotNull { name ->
        logLevelOf(name)?.let { ValueMapping.Exact(name, ValueMapping.Display(text = null, color = it.color)) }
    }

private val LogLevel.color: String
    get() =
        when (this) {
            LogLevel.CRITICAL, LogLevel.ERROR -> "red"
            LogLevel.WARNING -> "orange"
            LogLevel.INFO -> "blue"
            LogLevel.DEBUG, LogLevel.TRACE -> "text"
        }
