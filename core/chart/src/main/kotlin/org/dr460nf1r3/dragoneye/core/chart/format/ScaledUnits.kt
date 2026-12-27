package org.dr460nf1r3.dragoneye.core.chart.format

import java.text.Normalizer
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

private const val KILO = 1000.0
private const val KIBI = 1024.0
private const val DEFAULT_FINANCIAL_DECIMALS = 1
private val COUNT_PREFIXES = listOf("", "K", "M", "B", "T")
private val SI_PREFIXES = listOf("f", "p", "n", "µ", "m", "", "k", "M", "G", "T", "P", "E", "Z", "Y")
private val SI_BASE = SI_PREFIXES.indexOf("")
private val BINARY_PREFIXES = listOf("", "Ki", "Mi", "Gi", "Ti", "Pi", "Ei", "Zi", "Yi")

/**
 * A value of the data source has the suffix at the [offset], and each next suffix is [factor] times larger.
 * Ported from packages/grafana-data/src/valueFormats/baseFormatters.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun scaledUnits(
    factor: Double,
    suffixes: List<String>,
    offset: Int = 0,
): UnitFormat =
    UnitFormat { value, decimals ->
        val exact = if (value == 0.0) 0.0 else floor(log10(abs(value)) / log10(factor))
        val step = exact.toInt().coerceIn(-offset..suffixes.lastIndex - offset)
        val suffix = if (value.isFinite()) suffixes[offset + step] else ""
        FormattedValue(toFixed(value / factor.pow(step), decimals), suffix = suffix)
    }

/**
 * The symbol is always the same.
 * Ported from toFixedUnit in packages/grafana-data/src/valueFormats/valueFormats.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun fixedUnit(unit: String): UnitFormat =
    UnitFormat { value, decimals ->
        FormattedValue(toFixed(value, decimals), suffix = if (unit.isEmpty()) "" else " $unit")
    }

/** Ported from packages/grafana-data/src/valueFormats/baseFormatters.ts of Grafana 13.4.0 (Apache-2.0). */
internal fun prefixUnit(unit: String): UnitFormat =
    UnitFormat { value, decimals -> FormattedValue(toFixed(value, decimals), prefix = unit) }

/** Ported from packages/grafana-data/src/valueFormats/symbolFormatters.ts of Grafana 13.4.0 (Apache-2.0). */
internal fun binaryUnit(
    unit: String,
    offset: Int = 0,
): UnitFormat = scaledUnits(KIBI, BINARY_PREFIXES.map { " $it$unit" }, offset)

/** Ported from packages/grafana-data/src/valueFormats/symbolFormatters.ts of Grafana 13.4.0 (Apache-2.0). */
internal fun decimalUnit(
    unit: String,
    offset: Int = 0,
): UnitFormat = scaledUnits(KILO, SI_PREFIXES.map { " $it$unit" }, SI_BASE + offset)

/** The unit `µF` starts with a prefix, so its values are not in farad. */
internal fun prefixedDecimalUnit(unit: String): UnitFormat {
    val index = SI_PREFIXES.indexOfFirst { it.isNotEmpty() && it.normalized() == unit.take(1).normalized() }
    return if (index < 0) decimalUnit(unit) else decimalUnit(unit.drop(1), offset = index - SI_BASE)
}

// The micro sign and the Greek letter are the same prefix.
private fun String.normalized(): String = Normalizer.normalize(this, Normalizer.Form.NFKD)

/** Ported from packages/grafana-data/src/valueFormats/baseFormatters.ts of Grafana 13.4.0 (Apache-2.0). */
internal fun countUnit(symbol: String): UnitFormat {
    val scaled = scaledUnits(KILO, COUNT_PREFIXES)
    return UnitFormat { value, decimals ->
        scaled.format(value, decimals).run { copy(suffix = "$suffix $symbol") }
    }
}

/** Ported from packages/grafana-data/src/valueFormats/symbolFormatters.ts of Grafana 13.4.0 (Apache-2.0). */
internal fun currency(
    symbol: String,
    isSuffix: Boolean = false,
): UnitFormat {
    val scaled = scaledUnits(KILO, COUNT_PREFIXES)
    return UnitFormat { value, decimals ->
        val amount = scaled.format(abs(value), decimals)
        val sign = if (value < 0) "-" else ""
        if (isSuffix) {
            amount.copy(prefix = sign, suffix = amount.suffix + symbol)
        } else {
            amount.copy(prefix = sign + symbol)
        }
    }
}

/**
 * An amount of money without a short form. Ported from packages/grafana-data/src/valueFormats/symbolFormatters.ts of
 * Grafana 13.4.0 (Apache-2.0).
 */
internal fun fullCurrency(
    symbol: String,
    isSuffix: Boolean,
    locale: Locale,
): UnitFormat =
    UnitFormat { value, decimals ->
        val text =
            groupedText(
                value = value,
                minimum = decimals ?: 0,
                maximum = decimals ?: DEFAULT_FINANCIAL_DECIMALS,
                locale = locale,
            )
        if (isSuffix) FormattedValue(text, suffix = symbol) else FormattedValue(text, prefix = symbol)
    }

/** A number as the language of the user writes it, for example with a sign between the thousands. */
internal fun groupedText(
    value: Double,
    minimum: Int,
    maximum: Int,
    locale: Locale,
): String {
    val format = NumberFormat.getNumberInstance(locale)
    format.minimumFractionDigits = minimum
    format.maximumFractionDigits = maximum
    return if (value.isFinite()) format.format(value) else toFixed(value, null)
}
