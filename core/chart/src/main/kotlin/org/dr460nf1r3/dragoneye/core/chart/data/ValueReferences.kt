package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.property
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainNumber
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.links.filledWith
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column

private val WEB_ADDRESS = Regex("^https?://.+", RegexOption.IGNORE_CASE)
private val FIELD_PATH = Regex("""fields(?:\.([^.\[]+)|\[["']?(.+?)["']?\])(?:\.([A-Za-z0-9_]+))?""")

/** Whether the [address] is a web page. Another scheme can start any app of the phone. */
internal fun isWebAddress(address: String): Boolean = WEB_ADDRESS.matches(address)

/** The links of one value, with the values of its [row]. The [neighbours] are all fields of the frame. */
internal fun PanelField.linksAt(
    row: Int,
    neighbours: List<PanelField>,
): List<ValueLink> =
    options.links.orEmpty().mapNotNull { link ->
        val filled =
            link.filledWith { name, path ->
                referenced(name = name, path = path, row = row, neighbours = neighbours)
            }
        val title = filled.title.ifBlank { filled.url }
        if (title.isBlank()) {
            null
        } else {
            ValueLink(title = title, url = filled.url, address = filled.url.takeIf(::isWebAddress))
        }
    }

/**
 * The text for a reference, or null if its name is not known.
 * Ported from public/app/features/templating/dataMacros.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun PanelField.referenced(
    name: String,
    path: String?,
    row: Int,
    neighbours: List<PanelField>,
): String? =
    when (name) {
        "__value" -> if (path == "time") neighbours.timeAt(row) else valueAt(row, path)
        "__data" -> path?.let { ofRow(it, row, neighbours) }
        "__field" -> path?.let { field.property(path = it, source = this.name) }
        "__series" -> (frame.name ?: this.name).takeIf { path == "name" }
        else -> null
    }

private fun List<PanelField>.timeAt(row: Int): String =
    find { it.field.column is Column.Times }?.valueAt(row, part = "raw").orEmpty()

private fun PanelField.valueAt(
    row: Int,
    part: String?,
): String {
    val cell = field.column.cellAt(row)
    return when (part) {
        "raw" -> cell.plainText().orEmpty()
        "numeric" -> plainNumber(display.show(cell).number)
        "text" -> display.show(cell).value.text
        else -> display.show(cell).text
    }
}

private fun PanelField.ofRow(
    path: String,
    row: Int,
    neighbours: List<PanelField>,
): String {
    val (plain, quoted, part) = FIELD_PATH.matchEntire(path)?.destructured ?: return ofFrame(path)
    val key = plain.ifEmpty { quoted }
    val found =
        neighbours.find { it.field.name == key }
            ?: key.toIntOrNull()?.let(neighbours::getOrNull)
            ?: neighbours.find { it.options.displayName == key || it.field.labels["name"] == key }
    return found?.valueAt(row, part.ifEmpty { null }).orEmpty()
}

private fun PanelField.ofFrame(path: String): String =
    when (path) {
        "name" -> frame.name.orEmpty()
        "refId" -> frame.refId
        else -> ""
    }
