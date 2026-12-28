package org.dr460nf1r3.dragoneye.core.chart.format

import java.util.Locale

private const val KILO = 1000.0
private const val FINANCIAL = "financial"
private const val DEFAULT_NO = "-"
private val SHORT_SUFFIXES = listOf("", " K", " Mil", " Bil", " Tri", " Quadr", " Quint", " Sext", " Sept")

private val UNITS: Map<String, UnitFormat> =
    FIXED_UNITS + DECIMAL_UNITS + BINARY_UNITS + COUNT_UNITS + CURRENCIES + DURATION_UNITS + ELAPSED_UNITS +
        mapOf(
            "none" to fixedUnit(""),
            "short" to scaledUnits(KILO, SHORT_SUFFIXES),
            "farenheit" to fixedUnit("°F"),
            "pressurepsi" to scaledUnits(KILO, listOf("psi", "ksi", "Mpsi")),
        )

/**
 * The format of a unit of Grafana. A name that is not a unit is itself the symbol.
 * Ported from packages/grafana-data/src/valueFormats/valueFormats.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun unitFormatOf(
    unit: String?,
    region: Region,
): UnitFormat =
    when {
        unit.isNullOrEmpty() -> fixedUnit("")
        isDateUnit(unit) -> dateUnit(unit, region)
        else -> UNITS[unit] ?: plainUnits(region.locale)[unit] ?: customUnit(unit, region.locale)
    }

private fun customUnit(
    unit: String,
    locale: Locale,
): UnitFormat {
    val symbol = unit.substringAfter(':')
    return when (unit.substringBefore(':', missingDelimiterValue = "")) {
        "prefix" -> prefixUnit(symbol)
        "suffix" -> fixedUnit(symbol)
        "si" -> prefixedDecimalUnit(symbol)
        "count" -> countUnit(symbol)
        "currency" -> customCurrency(symbol, locale)
        "bool" -> booleanUnit(yes = symbol.substringBefore('/'), no = symbol.substringAfter('/', DEFAULT_NO))
        else -> fixedUnit(unit)
    }
}

private fun customCurrency(
    description: String,
    locale: Locale,
): UnitFormat {
    val parts = description.split(':')
    val symbol = parts.getOrNull(1)
    return when {
        parts.first() != FINANCIAL || symbol == null -> currency(description)
        symbol.isEmpty() -> fixedUnit("")
        else -> fullCurrency(symbol, isSuffix = parts.getOrNull(2) == "suffix", locale)
    }
}
