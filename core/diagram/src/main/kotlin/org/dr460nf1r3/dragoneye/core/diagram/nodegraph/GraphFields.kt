package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import org.dr460nf1r3.dragoneye.core.chart.mark.ShownField
import org.dr460nf1r3.dragoneye.core.chart.mark.ShownFrame
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneFact
import java.math.BigDecimal
import java.math.RoundingMode

private const val DETAIL = "detail__"
private const val DEFAULT_DECIMALS = 2

/** The fields of the frame with the nodes or with the edges. The case of a name has no meaning. */
internal class GraphFields(
    shown: ShownFrame,
) {
    private val fields = shown.fields
    val frame: Frame = shown.frame
    val size: Int = fields.maxOfOrNull { it.field.column.size } ?: 0
    val main: ShownField? = named("mainstat") ?: fields.firstOrNull { it.field.column is Column.Numbers }
    val secondary: ShownField? = named("secondarystat")

    fun named(name: String): ShownField? = fields.firstOrNull { it.field.name.equals(name, ignoreCase = true) }

    fun withPrefix(prefix: String): List<ShownField> = fields.filter { it.field.name.startsWith(prefix) }

    /** The two values and the details, without the empty ones. */
    fun factsAt(
        row: Int,
        texts: Pair<String, String>,
        arcs: List<ShownField> = emptyList(),
    ): List<PlaneFact> =
        listOfNotNull(
            main?.let { PlaneFact(name = it.shortName, value = texts.first) },
            secondary?.let { PlaneFact(name = it.shortName, value = texts.second) },
        ).plus((arcs + withPrefix(DETAIL)).map { PlaneFact(name = it.shortName, value = it.textAt(row)) })
            .filter { it.value.isNotEmpty() }
}

/** The name without the prefix that says what the field is for, unless the dashboard has a name for it. */
internal val ShownField.shortName: String
    get() = options.displayName ?: field.name.substringAfter("__")

internal fun ShownField?.plainAt(row: Int): String = this?.run { field.column.cellAt(row).plainText() }.orEmpty()

internal fun ShownField?.numberAt(row: Int): Double? =
    (this?.cellAt(row) as? CellValue.Number)?.run { value.takeIf { it.isFinite() } }

/** Null for a number that cannot be a length. */
internal fun ShownField?.lengthAt(row: Int): Float? = numberAt(row)?.run { toFloat().takeIf { it > 0 } }

internal fun ShownField?.isTrueAt(row: Int): Boolean =
    when (val cell = this?.cellAt(row)) {
        is CellValue.Flag -> {
            cell.isTrue
        }

        is CellValue.Number -> {
            cell.value != 0.0
        }

        is CellValue.Nested, is CellValue.Several, is CellValue.Text, is CellValue.Time, CellValue.Missing, null -> {
            false
        }
    }

/** The [unit] of the options of the panel wins over the one of the field. */
internal fun ShownField?.statAt(
    row: Int,
    unit: String?,
): String {
    val cell = this?.cellAt(row)
    return if (cell is CellValue.Number) statOf(cell.value, unit) else plainAt(row)
}

internal fun ShownField?.statOf(
    value: Double,
    unit: String?,
): String {
    val options = this?.options
    return statText(value = value, unit = unit ?: options?.unit, decimals = options?.decimals)
}

private fun ShownField.cellAt(row: Int) = field.column.cellAt(row)

/** Ported from public/app/plugins/panel/nodeGraph/utils.ts of Grafana 13.4.0 (AGPL-3.0-only). */
internal fun statText(
    value: Double,
    unit: String?,
    decimals: Int?,
): String {
    if (!value.isFinite()) return ""
    val scale = decimals?.takeIf { it > 0 } ?: DEFAULT_DECIMALS
    val number = BigDecimal(value).setScale(scale, RoundingMode.HALF_UP).toPlainString()
    return listOfNotNull(number, unit?.takeIf { it.isNotEmpty() }).joinToString(" ")
}
