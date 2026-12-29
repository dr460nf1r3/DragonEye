package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainNumber
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.transform.TransformationProblem
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

private const val PERCENT = 100.0
private const val DECIMAL = 10.0
private const val DIGITS = 3
private const val MOST_DECIMALS = 100
private const val MILLISECONDS_OF_MINUTE = 60_000
private const val DATE = "YYYY-MM-DD HH:mm:ss"
private const val DATE_WITH_MILLISECONDS = "YYYY-MM-DD HH:mm:ss.SSS"

// The number that a value is multiplied with, and the sign behind it. The other units need the formats of a chart.
private val UNITS =
    mapOf(
        null to (1.0 to ""),
        "" to (1.0 to ""),
        "none" to (1.0 to ""),
        "string" to (1.0 to ""),
        "percent" to (1.0 to "%"),
        "percentunit" to (PERCENT to "%"),
    )

/**
 * Writes the values of a field into a text. The options of the panel do not count here, because Grafana applies them
 * after the transformations. A field with another unit or with mappings is a problem, because its text would be wrong.
 * Ported from packages/grafana-data/src/field/displayProcessor.ts and
 * packages/grafana-data/src/valueFormats/valueFormats.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal class TemplateValue(
    private val field: Field,
    decimals: Int?,
    zone: ZoneId,
) {
    private val options = field.options
    private val places = decimals ?: options.decimals
    private val unit =
        UNITS[options.unit]
            ?: throw TransformationProblem("A template cannot write the unit ${options.unit.orEmpty()}.")
    private val time = TimeFormat(if (field.column.isShort()) DATE_WITH_MILLISECONDS else DATE, zone)

    init {
        if (!options.mappings.isNullOrEmpty()) throw TransformationProblem("A template cannot write value mappings.")
    }

    fun textOf(row: Int): String =
        when (val cell = field.column.cellAt(row)) {
            is CellValue.Number -> numberText(cell.value)
            is CellValue.Time -> time.textOf(cell.epochMilliseconds)
            is CellValue.Text -> cell.value.ifEmpty { options.noValue.orEmpty() }
            is CellValue.Flag, is CellValue.Several -> cell.plainText().orEmpty()
            is CellValue.Nested, CellValue.Missing -> ""
        }

    private fun numberText(value: Double): String {
        val (factor, sign) = unit
        return if (value.isNaN()) value.toString() else fixedNumber(value * factor, places) + sign
    }
}

// The milliseconds are of interest only if all times are in one minute.
private fun Column.isShort(): Boolean {
    val times = (this as? Column.Times)?.epochMilliseconds.orEmpty()
    return times.size > 1 && abs((times.last() ?: 0) - (times.first() ?: 0)) < MILLISECONDS_OF_MINUTE
}

private fun fixedNumber(
    value: Double,
    decimals: Int?,
): String {
    if (value.isInfinite()) return if (value > 0) "∞" else "-∞"
    val places = decimals?.coerceIn(0..MOST_DECIMALS) ?: automaticPlaces(value)
    val factor = DECIMAL.pow(places)
    val text = plainNumber(roundedHalfUp(value * factor) / factor)
    val missing = places - text.substringAfter('.', "").length
    return if (missing <= 0 || 'e' in text) text else (if ('.' in text) text else "$text.") + "0".repeat(missing)
}

private fun automaticPlaces(value: Double): Int =
    if (value % 1 == 0.0) 0 else (DIGITS - 1 - floor(log10(abs(value))).toInt()).coerceAtLeast(0)
