package org.dr460nf1r3.dragoneye.core.chart.format

import java.math.BigDecimal
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow

private const val DECIMAL = 10.0
private const val MAX_DECIMALS = 100

// Numbers of this size have no fraction, so adding a half would change them.
private const val LARGEST_FRACTION = 4_503_599_627_370_496.0

// The size of a number at which JavaScript changes to an exponent.
private val PLAIN_NUMBERS = 1e-6..<1e21
private const val AUTOMATIC_DIGITS = 3
private const val HALF = 0.5

/** Ported from packages/grafana-data/src/valueFormats/baseFormatters.ts of Grafana 13.4.0 (Apache-2.0). */
internal fun toFixed(
    value: Double,
    decimals: Int?,
): String {
    if (!value.isFinite()) return specialText(value)
    val places = decimals?.coerceIn(0..MAX_DECIMALS) ?: automaticDecimals(value)
    val factor = DECIMAL.pow(places)
    val scaled = roundHalfUp(value * factor) / factor
    val number = numberText(if (scaled.isFinite()) scaled else value)
    return if ('e' in number) number else number.withDecimals(places)
}

/** The shortest text of a number, as JavaScript writes it. */
internal fun numberText(value: Double): String {
    if (!value.isFinite()) return specialText(value)
    val number = BigDecimal(value.toString()).stripTrailingZeros()
    return when {
        value == 0.0 -> "0"
        abs(value) in PLAIN_NUMBERS -> number.toPlainString()
        else -> exponentText(number)
    }
}

internal fun roundHalfUp(value: Double): Double = if (abs(value) >= LARGEST_FRACTION) value else floor(value + HALF)

private fun specialText(value: Double): String =
    when {
        value.isNaN() -> "NaN"
        value > 0 -> "∞"
        else -> "-∞"
    }

private fun exponentText(number: BigDecimal): String {
    val digits = number.unscaledValue().abs().toString()
    val exponent = digits.length - 1 - number.scale()
    val sign = if (number.signum() < 0) "-" else ""
    val fraction =
        digits
            .drop(1)
            .ifEmpty { null }
            ?.let { ".$it" }
            .orEmpty()
    return sign + digits.first() + fraction + "e" + (if (exponent > 0) "+" else "") + exponent
}

private fun String.withDecimals(places: Int): String {
    val existing = substringAfter('.', missingDelimiterValue = "").length
    return when {
        existing >= places -> this
        existing == 0 -> this + "." + "0".repeat(places)
        else -> this + "0".repeat(places - existing)
    }
}

// Three digits, but none after the point of a whole number.
private fun automaticDecimals(value: Double): Int =
    if (value % 1 == 0.0) {
        0
    } else {
        (AUTOMATIC_DIGITS - 1 - floor(ln(abs(value)) / ln(DECIMAL)).toInt()).coerceAtLeast(0)
    }
