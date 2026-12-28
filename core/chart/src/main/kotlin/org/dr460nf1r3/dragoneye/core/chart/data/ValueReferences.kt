package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.DisplayText
import org.dr460nf1r3.dragoneye.core.chart.format.property
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainNumber
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column

private const val FIELDS = "fields"
private const val KEY_AND_PART = 2

/**
 * The text for a reference in a link of the [shown] value, or null if its name is not known.
 * Ported from public/app/features/templating/dataMacros.ts of Grafana 13.4.0 (AGPL-3.0-only).
 * Ported from packages/scenes/src/variables/macros/dataMacros.ts of Grafana Scenes 9.3.0 (Apache-2.0).
 */
internal fun PanelField.referenced(
    name: String,
    path: List<String>,
    row: Int?,
    shown: DisplayText,
): String? =
    when (name) {
        "__value" -> valueText(path.joinToString("."), row, shown)
        "__data" -> row?.takeIf { path.isNotEmpty() }?.let { ofRow(it, path) }
        "__field" -> path.takeIf { it.isNotEmpty() }?.let { field.property(path = it, source = this.name) }
        "__series" -> (frame.name?.ifEmpty { null } ?: this.name).takeIf { path == listOf("name") }
        else -> null
    }

private fun PanelField.valueText(
    part: String,
    row: Int?,
    shown: DisplayText,
): String =
    when (part) {
        "time" -> {
            row?.let(::timeAt).orEmpty()
        }

        "raw" -> {
            if (row == null) {
                shown.numberText()
            } else {
                field.column
                    .cellAt(row)
                    .plainText()
                    .orEmpty()
            }
        }

        "numeric" -> {
            shown.numberText()
        }

        else -> {
            shown.text
        }
    }

private fun PanelField.timeAt(row: Int): String =
    ofFrame()
        .find { it.field.column is Column.Times }
        ?.run { field.column.cellAt(row).plainText() }
        .orEmpty()

// Unlike the value of the panel, a part of another cell has no unit.
private fun DisplayText.part(name: String?): String =
    when (name) {
        "numeric" -> numberText()
        "text" -> value.text
        else -> text
    }

private fun DisplayText.numberText(): String = if (number.isNaN()) "" else plainNumber(number)

private fun PanelField.ofRow(
    row: Int,
    path: List<String>,
): String =
    when (path.first()) {
        "name" -> {
            frame.name.orEmpty()
        }

        "refId" -> {
            frame.refId
        }

        FIELDS -> {
            path
                .getOrNull(1)
                ?.let(::fieldNamed)
                ?.cellText(row, path.getOrNull(KEY_AND_PART))
                .orEmpty()
        }

        else -> {
            ""
        }
    }

private fun PanelField.cellText(
    row: Int,
    part: String?,
): String =
    if (part == "raw") {
        field.column
            .cellAt(row)
            .plainText()
            .orEmpty()
    } else {
        shownAt(row).part(part)
    }

private fun PanelField.fieldNamed(key: String): PanelField? {
    val all = ofFrame()
    return all.find { it.field.name == key }
        ?: key.toIntOrNull()?.let(all::getOrNull)
        ?: all.find { it.options.displayName == key || it.field.labels["name"] == key }
}
