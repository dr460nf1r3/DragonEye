package org.dr460nf1r3.dragoneye.core.chart.format

import kotlin.math.abs

private const val TIME_TICKS = 100
private const val NANOSECOND = " ns"
private const val MICROSECOND = " µs"
private const val MILLISECOND = " ms"
private const val SECOND = " s"
private const val MINUTE = " min"
private const val HOUR = " hour"
private const val DAY = " day"
private const val WEEK = " week"
private const val YEAR = " year"

private val NANOSECONDS =
    listOf(
        DurationStep(limit = 1e3, suffix = NANOSECOND),
        DurationStep(limit = 1e6, suffix = MICROSECOND, divisor = 1e3),
        DurationStep(limit = 1e9, suffix = MILLISECOND, divisor = 1e6),
        DurationStep(limit = 6e10, suffix = SECOND, divisor = 1e9),
        DurationStep(limit = 3.6e12, suffix = MINUTE, divisor = 6e10),
        DurationStep(limit = 8.64e13, suffix = HOUR, divisor = 3.6e12),
        DurationStep(suffix = DAY, divisor = 8.64e13),
    )
private val MICROSECONDS =
    listOf(
        DurationStep(limit = 1e3, suffix = MICROSECOND),
        DurationStep(limit = 1e6, suffix = MILLISECOND, divisor = 1e3),
        DurationStep(suffix = SECOND, divisor = 1e6),
    )
private val MILLISECONDS =
    listOf(
        DurationStep(limit = 1e3, suffix = MILLISECOND),
        DurationStep(limit = 6e4, suffix = SECOND, divisor = 1e3),
        DurationStep(limit = 3.6e6, suffix = MINUTE, divisor = 6e4),
        DurationStep(limit = 8.64e7, suffix = HOUR, divisor = 3.6e6),
        DurationStep(limit = 3.1536e10, suffix = DAY, divisor = 8.64e7),
        DurationStep(suffix = YEAR, divisor = 3.1536e10),
    )
private val SECONDS =
    listOf(
        DurationStep(limit = 1e-6, suffix = NANOSECOND, multiplier = 1e9),
        DurationStep(limit = 1e-3, suffix = MICROSECOND, multiplier = 1e6),
        DurationStep(limit = 1.0, suffix = MILLISECOND, multiplier = 1e3),
        DurationStep(limit = 60.0, suffix = SECOND),
        DurationStep(limit = 3_600.0, suffix = MINUTE, divisor = 60.0),
        DurationStep(limit = 86_400.0, suffix = HOUR, divisor = 3_600.0),
        DurationStep(limit = 604_800.0, suffix = DAY, divisor = 86_400.0),
        DurationStep(limit = 31_536_000.0, suffix = WEEK, divisor = 604_800.0),
        DurationStep(suffix = YEAR, divisor = 3.15569e7),
    )
private val MINUTES =
    listOf(
        DurationStep(limit = 60.0, suffix = MINUTE, hasPlural = false),
        DurationStep(limit = 1_440.0, suffix = HOUR, divisor = 60.0),
        DurationStep(limit = 10_080.0, suffix = DAY, divisor = 1_440.0),
        DurationStep(limit = 604_800.0, suffix = WEEK, divisor = 10_080.0),
        DurationStep(suffix = YEAR, divisor = 5.25948e5),
    )
private val HOURS =
    listOf(
        DurationStep(limit = 24.0, suffix = HOUR, hasPlural = false),
        DurationStep(limit = 168.0, suffix = DAY, divisor = 24.0),
        DurationStep(limit = 8_760.0, suffix = WEEK, divisor = 168.0),
        DurationStep(suffix = YEAR, divisor = 8_760.0),
    )
private val DAYS =
    listOf(
        DurationStep(limit = 7.0, suffix = DAY),
        DurationStep(limit = 365.0, suffix = WEEK, divisor = 7.0),
        DurationStep(suffix = YEAR, divisor = 365.0),
    )
private val PLURALS = setOf(MINUTE, HOUR, DAY, WEEK, YEAR)

/**
 * The units that change from a short to a long duration. Ported from
 * packages/grafana-data/src/valueFormats/dateTimeFormatters.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal val DURATION_UNITS: Map<String, UnitFormat> =
    mapOf(
        "ns" to scaledDuration(NANOSECONDS),
        "µs" to scaledDuration(MICROSECONDS),
        "ms" to scaledDuration(MILLISECONDS),
        "s" to seconds(),
        "m" to scaledDuration(MINUTES),
        "h" to scaledDuration(HOURS),
        "d" to scaledDuration(DAYS),
        "timeticks" to UnitFormat { value, decimals -> seconds().format(value / TIME_TICKS, decimals) },
    )

// Zero would have the smallest unit, which no other value of the series has.
private fun seconds(): UnitFormat {
    val scaled = scaledDuration(SECONDS)
    return UnitFormat { value, decimals ->
        if (value == 0.0) FormattedValue("0", suffix = SECOND) else scaled.format(value, decimals)
    }
}

private fun scaledDuration(steps: List<DurationStep>): UnitFormat =
    UnitFormat { value, decimals ->
        val step = steps.firstOrNull { abs(value) < it.limit } ?: steps.last()
        val number = value * step.multiplier / step.divisor
        val isPlural = step.hasPlural && step.suffix in PLURALS && abs(number) > 1
        FormattedValue(toFixed(number, decimals), suffix = if (isPlural) step.suffix + "s" else step.suffix)
    }
