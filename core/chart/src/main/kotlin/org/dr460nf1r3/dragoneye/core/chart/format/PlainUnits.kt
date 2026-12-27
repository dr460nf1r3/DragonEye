package org.dr460nf1r3.dragoneye.core.chart.format

import java.math.BigDecimal
import java.util.Locale
import kotlin.math.abs

private const val HEX = 16
private const val PERCENT = 100.0
private const val LOCALE_DECIMALS = 3
private const val BOOLEAN = "bool"
private const val MAX_SCIENTIFIC_DECIMALS = 20
private const val TENS = 10
private const val HUNDREDS = 100
private val TEENS = 11L..13L
private val ORDINAL_SUFFIXES = mapOf(1L to "st", 2L to "nd", 3L to "rd")

/** Ported from packages/grafana-data/src/valueFormats/arithmeticFormatters.ts of Grafana 13.4.0 (Apache-2.0). */
internal fun plainUnits(locale: Locale): Map<String, UnitFormat> =
    mapOf(
        "string" to UnitFormat { value, _ -> FormattedValue(numberText(value)) },
        "percent" to UnitFormat { value, decimals -> FormattedValue(toFixed(value, decimals), suffix = "%") },
        "percentunit" to
            UnitFormat { value, decimals -> FormattedValue(toFixed(value * PERCENT, decimals), suffix = "%") },
        "hex" to UnitFormat { value, decimals -> FormattedValue(hexText(value, decimals, prefix = "")) },
        "hex0x" to UnitFormat { value, decimals -> FormattedValue(hexText(value, decimals, prefix = "0x")) },
        "sci" to UnitFormat { value, decimals -> FormattedValue(scientificText(value, decimals)) },
        "ordinal" to UnitFormat { value, _ -> ordinalValue(value) },
        "locale" to
            UnitFormat { value, decimals ->
                FormattedValue(
                    groupedText(value = value, minimum = 0, maximum = decimals ?: LOCALE_DECIMALS, locale = locale),
                )
            },
        BOOLEAN to booleanUnit(yes = "True", no = "False"),
        "bool_yes_no" to booleanUnit(yes = "Yes", no = "No"),
        "bool_on_off" to booleanUnit(yes = "On", no = "Off"),
    )

/** Ported from packages/grafana-data/src/valueFormats/baseFormatters.ts of Grafana 13.4.0 (Apache-2.0). */
internal fun booleanUnit(
    yes: String,
    no: String,
): UnitFormat = UnitFormat { value, _ -> FormattedValue(if (value == 0.0 || value.isNaN()) no else yes) }

internal fun isBooleanUnit(unit: String): Boolean = unit.startsWith(BOOLEAN)

internal fun ordinalSuffix(value: Long): String =
    ORDINAL_SUFFIXES[abs(value) % TENS]?.takeUnless { abs(value) % HUNDREDS in TEENS } ?: "th"

private fun ordinalValue(value: Double): FormattedValue {
    val rounded = roundHalfUp(value)
    return if (value.isFinite()) {
        FormattedValue(numberText(rounded), suffix = ordinalSuffix(rounded.toLong()))
    } else {
        FormattedValue(toFixed(value, null))
    }
}

private fun hexText(
    value: Double,
    decimals: Int?,
    prefix: String,
): String {
    val number = toFixed(value, decimals).toDoubleOrNull()?.takeIf(Double::isFinite) ?: return toFixed(value, null)
    val whole = abs(number).toLong()
    val sign = if (number < 0) "-" else ""
    return sign + prefix + whole.toString(HEX).uppercase(Locale.ROOT) + hexFraction(abs(number) - whole)
}

private fun hexFraction(fraction: Double): String {
    var rest = fraction
    val digits =
        buildString {
            while (rest > 0 && length < HEX) {
                rest *= HEX
                append(rest.toInt().toString(HEX))
                rest -= rest.toInt()
            }
        }
    return if (digits.isEmpty()) "" else "." + digits.uppercase(Locale.ROOT)
}

private fun scientificText(
    value: Double,
    decimals: Int?,
): String {
    if (!value.isFinite()) return toFixed(value, null)
    val shortest = BigDecimal(value.toString()).stripTrailingZeros()
    val digits = decimals?.coerceIn(0..MAX_SCIENTIFIC_DECIMALS) ?: shortest.precision() - 1
    val (number, exponent) = String.format(Locale.ROOT, "%.${digits}e", value).split("e")
    return number + "e" + exponent.take(1) + exponent.drop(1).trimStart('0').ifEmpty { "0" }
}
