package org.dr460nf1r3.dragoneye.core.dashboard.fields

import java.math.BigDecimal
import kotlin.math.abs

// The size of a number at which JavaScript changes to an exponent.
private val PLAIN_NUMBERS = 1e-6..<1e21

/** The shortest text of a number, as JavaScript writes it. */
public fun plainNumber(value: Double): String {
    if (!value.isFinite()) return value.toString()
    val number = BigDecimal(value.toString()).stripTrailingZeros()
    return when {
        value == 0.0 -> "0"
        abs(value) in PLAIN_NUMBERS -> number.toPlainString()
        else -> exponentText(number)
    }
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
