package org.dr460nf1r3.dragoneye.core.assistant.read

import java.math.BigDecimal
import java.math.MathContext

private const val DIGITS = 6
private const val LONGEST_NUMBER = 20

/** A number with six digits, which is enough to compare values and needs few tokens. */
internal fun numberText(value: Double): String {
    if (!value.isFinite()) return value.toString()
    val rounded = BigDecimal(value).round(MathContext(DIGITS)).stripTrailingZeros()
    return rounded.toPlainString().takeIf { it.length <= LONGEST_NUMBER } ?: rounded.toString()
}
