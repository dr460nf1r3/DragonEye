package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import java.math.BigDecimal

private const val FIELDS = "fields"
private const val PARTS_BEFORE_FIELD_PART = 2

/**
 * The names `__value`, `__data`, `__series` and `__field`, which only exist in the links of a [point].
 *
 * Ported from `packages/scenes/src/variables/macros/dataMacros.ts` and
 * `packages/scenes/src/variables/macros/templateProxies.ts` of Grafana Scenes 9.3.0 (Apache-2.0).
 */
internal class PointNames(
    private val point: DataPoint,
) {
    private val field = point.frame.fields[point.column]

    /** Null if the point does not have the name. The reference then stays in the text. */
    fun textOf(reference: Reference): String? {
        val parts = reference.path?.parts.orEmpty()
        return when (reference.name) {
            "__value" -> valueText(parts.joinToString("."))
            "__data" -> point.row?.takeIf { parts.isNotEmpty() }?.let { rowText(it, parts) }
            "__series" -> point.seriesName.takeIf { parts == listOf("name") }
            "__field" -> parts.takeIf { it.isNotEmpty() }?.let(::fieldText)
            else -> null
        }
    }

    private fun valueText(part: String): String =
        when (part) {
            "raw", "numeric" -> if (point.row == null) numberText(point.number) else field.rawText(point.row)
            "time" -> point.row?.let(::timeText).orEmpty()
            else -> point.text
        }

    private fun timeText(row: Int): String =
        point.frame.fields
            .find { it.column is Column.Times }
            ?.rawText(row)
            .orEmpty()

    private fun rowText(
        row: Int,
        parts: List<String>,
    ): String =
        when (parts.first()) {
            "name" -> {
                point.frame.name.orEmpty()
            }

            "refId" -> {
                point.frame.refId
            }

            FIELDS -> {
                val part = parts.getOrNull(PARTS_BEFORE_FIELD_PART)
                parts
                    .getOrNull(1)
                    ?.let(::fieldNamed)
                    ?.let { cellText(it, row, part) }
                    .orEmpty()
            }

            else -> {
                ""
            }
        }

    private fun fieldNamed(name: String): Field? =
        name.toIntOrNull()?.let(point.frame.fields::getOrNull) ?: point.frame.fields.find { it.name == name }

    // Grafana has the unit only in the text of the cell itself and not in its part `text`.
    private fun cellText(
        cell: Field,
        row: Int,
        part: String?,
    ): String = if (part == null && cell === field) point.text else cell.rawText(row)

    private fun fieldText(parts: List<String>): String =
        when (parts.first()) {
            "name" -> field.name
            "displayName" -> point.seriesName.ifEmpty { field.name }
            "labels", "formattedLabels" -> labelText(parts.drop(1).joinToString("."))
            else -> ""
        }

    private fun labelText(label: String): String =
        when (label) {
            "" -> {
                field.labels.entries.joinToString(", ") { (name, value) -> "$name=\"$value\"" }
            }

            "__values" -> {
                field.labels.values
                    .sorted()
                    .joinToString(", ")
            }

            else -> {
                field.labels[label].orEmpty()
            }
        }
}

private fun Field.rawText(row: Int): String =
    when (val cells = column) {
        is Column.Times -> {
            cells.epochMilliseconds
                .getOrNull(row)
                ?.toString()
                .orEmpty()
        }

        is Column.Numbers -> {
            numberText(cells.values.getOrNull(row))
        }

        is Column.Texts -> {
            cells.values.getOrNull(row).orEmpty()
        }

        is Column.Booleans -> {
            cells.values
                .getOrNull(row)
                ?.toString()
                .orEmpty()
        }
    }

// JavaScript writes a whole number without a decimal point.
private fun numberText(number: Double?): String =
    when {
        number == null -> ""
        number.isFinite() -> BigDecimal.valueOf(number).stripTrailingZeros().toPlainString()
        else -> number.toString()
    }
