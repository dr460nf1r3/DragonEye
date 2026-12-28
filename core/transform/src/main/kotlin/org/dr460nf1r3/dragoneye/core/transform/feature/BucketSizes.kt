package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.transform.standard.leadingInteger
import org.dr460nf1r3.dragoneye.core.transform.standard.scriptNumber
import java.math.BigDecimal

private const val SMALLEST_EXPONENT = -16
private const val LARGEST_EXPONENT = 15
private const val FIRST_HALF = 2
private const val LAST_HALF = 19
private const val HALF = "0.5"

private const val SECOND = 1000L
private const val MINUTE = 60 * SECOND
private const val HOUR = 60 * MINUTE
private const val DAY = 24 * HOUR
private const val WEEK = 7 * DAY
private const val MONTH = 30 * DAY
private const val YEAR = 365 * DAY

private val NUMBER_SIZES: List<Double> =
    (SMALLEST_EXPONENT..LARGEST_EXPONENT).flatMap { exponent ->
        val sizes =
            (FIRST_HALF..LAST_HALF).map { (BigDecimal(it) * BigDecimal(HALF)).movePointRight(exponent).toDouble() }
        sizes.filter { it < 1 || it % 1 == 0.0 }
    }

private val TIME_SIZES: List<Double> =
    mapOf(
        1L to "1 2 4 5 10 20 25 40 50 100 200 250 400 500",
        SECOND to "1 2 4 5 10 15 20 30",
        MINUTE to "1 2 4 5 10 15 20 30",
        HOUR to "1 2 4 6 8 12 18",
        DAY to "1 2 3 4 5 6 7 10 15 30 45 60 90 180",
        YEAR to "1 2 3 4 5 6 7 8 9 10",
    ).flatMap { (unit, multiples) -> multiples.split(' ').map { it.toDouble() * unit } }

private val UNITS =
    mapOf(
        setOf("y", "Y", "years") to YEAR,
        setOf("M", "months") to MONTH,
        setOf("w", "W", "weeks") to WEEK,
        setOf("d", "D", "days") to DAY,
        setOf("h", "H", "hours") to HOUR,
        setOf("m", "minutes") to MINUTE,
        setOf("s", "S", "seconds") to SECOND,
    ).flatMap { (names, unit) -> names.map { it to unit } }.toMap()

private val PART = Regex("""([0-9]+)(.+)""")
private val MILLISECONDS = Regex("""([0-9]+)ms$""", RegexOption.IGNORE_CASE)

/**
 * The largest size for people that is not above [wanted].
 * Ported from public/app/features/transformers/calculateHeatmap/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun niceNumberSize(wanted: Double): Double = NUMBER_SIZES.largestUpTo(wanted)

/**
 * The same as [niceNumberSize] for a time in milliseconds.
 * Ported from public/app/features/transformers/calculateHeatmap/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun niceTimeSize(wanted: Double): Double = TIME_SIZES.largestUpTo(wanted)

private fun List<Double>.largestUpTo(wanted: Double): Double = lastOrNull { it <= wanted } ?: first()

/**
 * A number of milliseconds or a duration such as `1h 30m`. Null for another text. A month has 30 days and a year 365,
 * because the length does not depend on the time of the calculation here.
 * Ported from public/app/features/transformers/calculateHeatmap/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun bucketMilliseconds(text: String): Long? {
    val parts = text.trim().split(' ').map(::partMilliseconds)
    return when {
        !scriptNumber(text).isNaN() -> leadingInteger(text)
        null !in parts -> parts.filterNotNull().sum()
        else -> MILLISECONDS.find(text)?.run { groupValues.last().toLongOrNull() }
    }
}

private fun partMilliseconds(text: String): Long? {
    val (length, unit) = PART.find(text)?.destructured ?: return null
    return UNITS[unit]?.let { milliseconds -> length.toLongOrNull()?.times(milliseconds) }
}
