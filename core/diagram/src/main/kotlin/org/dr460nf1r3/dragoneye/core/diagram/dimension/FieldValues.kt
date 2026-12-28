package org.dr460nf1r3.dragoneye.core.diagram.dimension

import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.chart.mark.ShownField
import org.dr460nf1r3.dragoneye.core.chart.mark.ShownFrame
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension

private val NO_ALPHA =
    Regex("""transparent|#[0-9a-f]{6}00|#[0-9a-f]{3}0|(rgb|hsl)a\(.*,[ \t\r\n]*0(\.0+)?[ \t\r\n]*\)""")

/**
 * What the options of a canvas are with the newest values of the data. Ported from
 * public/app/features/dimensions/utils.ts, public/app/features/dimensions/color.ts and
 * public/app/features/dimensions/text.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal class FieldValues(
    private val frames: List<ShownFrame>,
) {
    fun find(name: String?): ShownField? = frames.firstNotNullOfOrNull { it.find(name) }

    /** Null for a transparent colour. */
    fun colorOf(source: Dimension.Color): MarkColor? {
        val field = find(source.field)
        return if (field == null) markOf(source.fixed) else field.lastRow?.let(field::colorAt) ?: field.ownColor
    }

    fun textOf(source: Dimension.Text): String {
        val field = fieldOf(source)
        return if (field == null) source.fixed else field.lastRow?.let(field::textAt).orEmpty()
    }

    fun fieldOf(source: Dimension.Text): ShownField? =
        if (source.field == "") frames.firstNotNullOfOrNull { it.firstWithTexts } else find(source.field)

    fun scaleOf(source: Dimension.Scale): ScaleValues = ScaleValues(source, find(source.field))
}

internal fun ShownFrame.find(name: String?): ShownField? =
    if (name.isNullOrEmpty()) null else fields.firstOrNull { it.field.name == name || it.name == name }

internal val ShownFrame.firstWithTexts: ShownField? get() = fields.firstOrNull { it.field.column is Column.Texts }

/** Null for a transparent colour. */
internal fun markOf(color: String): MarkColor? =
    if (NO_ALPHA.matches(color.trim().lowercase())) null else MarkColor.named(color)

/** The last row with a value. */
internal val ShownField.lastRow: Int?
    get() = (0 until field.column.size).lastOrNull { field.column.cellAt(it) != CellValue.Missing }

internal fun ShownField?.plainAt(row: Int): String = this?.run { field.column.cellAt(row).plainText() }.orEmpty()

/** As far from the middle of a plane as an element can be. A float still knows a tenth of a unit there. */
internal const val FARTHEST: Float = 1_000_000f

/** A place or a length on a plane. */
internal fun ShownField?.lengthAt(row: Int): Float? =
    numberAt(row)?.run { toFloat().coerceIn(minimumValue = -FARTHEST, maximumValue = FARTHEST) }

internal fun ShownField?.numberAt(row: Int): Double? =
    (this?.run { field.column.cellAt(row) } as? CellValue.Number)?.run { value.takeIf { it.isFinite() } }
