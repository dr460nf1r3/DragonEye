package org.dr460nf1r3.dragoneye.core.chart.format

import kotlin.math.floor

private const val SECOND = 1000.0
private const val MINUTE = 60_000.0
private const val HOUR = 3_600_000.0
private const val DAY = 86_400_000.0
private const val ALL_PARTS = 4
private const val AGO = " ago"
private const val MILLISECONDS = "milliseconds"
private val INTERVALS =
    listOf(
        "year" to 3.1536e10,
        "month" to 2.592e9,
        "week" to 6.048e8,
        "day" to DAY,
        "hour" to HOUR,
        "minute" to MINUTE,
        "second" to SECOND,
        "millisecond" to 1.0,
    )

/**
 * The units that write a duration in parts. Ported from packages/grafana-data/src/valueFormats/dateTimeFormatters.ts of
 * Grafana 13.4.0 (Apache-2.0).
 */
internal val ELAPSED_UNITS: Map<String, UnitFormat> =
    mapOf(
        "dtdurationms" to
            UnitFormat { value, decimals ->
                durationText(value = value, decimals = decimals, unit = MILLISECONDS, size = 1.0)
            },
        "dtdurations" to
            UnitFormat { value, decimals ->
                durationText(value = value, decimals = decimals, unit = "seconds", size = SECOND)
            },
        "dthms" to UnitFormat { value, _ -> withSign(value) { clockText(it) } },
        "dtdhms" to UnitFormat { value, _ -> withSign(value) { daysAndClockText(it) } },
        "clockms" to UnitFormat { value, decimals -> FormattedValue(partsText(value, decimals)) },
        "clocks" to UnitFormat { value, decimals -> FormattedValue(partsText(value * SECOND, decimals)) },
    )

private fun withSign(
    value: Double,
    text: (Double) -> String,
): FormattedValue =
    when {
        !value.isFinite() -> FormattedValue(toFixed(value, null))
        value < 0 -> FormattedValue(text(-value), suffix = AGO)
        else -> FormattedValue(text(value))
    }

// After the largest part there are only as many parts as the dashboard has decimals.
private fun durationText(
    value: Double,
    decimals: Int?,
    unit: String,
    size: Double,
): FormattedValue =
    if (value == 0.0) {
        FormattedValue("0", suffix = " $unit")
    } else {
        withSign(value) { positive ->
            val count = (decimals ?: 0).coerceAtLeast(0) + 1
            durationParts(positive * size).take(count).joinToString().ifEmpty {
                fractionText(positive * size, decimals)
            }
        }
    }

private fun durationParts(milliseconds: Double): List<String> {
    var rest = milliseconds
    return INTERVALS
        .dropWhile { (_, length) -> milliseconds < length }
        .map { (name, length) ->
            val amount = floor(rest / length)
            rest %= length
            val unit = if (amount == 1.0) name else name + "s"
            "${numberText(amount)} $unit"
        }
}

private fun fractionText(
    milliseconds: Double,
    decimals: Int?,
): String {
    val text = toFixed(milliseconds, decimals).takeIf { it.toDoubleOrNull() != 0.0 } ?: toFixed(milliseconds, null)
    return text + " " + if (text.toDoubleOrNull() == 1.0) MILLISECONDS.dropLast(1) else MILLISECONDS
}

private fun daysAndClockText(seconds: Double): String {
    val length = DAY / SECOND
    val days = floor(seconds / length)
    return (if (days > 0) numberText(days) + " d " else "") + clockText(seconds - days * length)
}

private fun clockText(seconds: Double): String =
    listOf(HOUR, MINUTE, SECOND).joinToString(":") { part ->
        val amount = floor(seconds * SECOND / part).toLong()
        (if (part == HOUR) amount else amount % SEXAGESIMAL).toString().padStart(2, padChar = '0')
    }

private const val SEXAGESIMAL = 60
private const val MILLISECOND_DIGITS = 3

private fun partsText(
    milliseconds: Double,
    decimals: Int?,
): String {
    if (!milliseconds.isFinite()) return toFixed(milliseconds, null)
    val time = milliseconds.toLong()
    val hours = time / HOUR.toLong()
    val parts =
        listOf(
            time / MINUTE.toLong() % SEXAGESIMAL to "m",
            time / SECOND.toLong() % SEXAGESIMAL to "s",
            Math.floorMod(time, SECOND.toLong()) to "ms",
        ).map { (amount, unit) ->
            amount.toString().padStart(if (unit == "ms") MILLISECOND_DIGITS else 2, padChar = '0') + unit
        }
    val shown =
        when {
            hours > 0 -> listOf("${hours}h") + parts
            milliseconds >= MINUTE -> parts
            milliseconds >= SECOND -> parts.drop(1)
            else -> parts.takeLast(1)
        }
    return shown.take((decimals ?: ALL_PARTS).coerceAtLeast(0) + 1).joinToString(":")
}
