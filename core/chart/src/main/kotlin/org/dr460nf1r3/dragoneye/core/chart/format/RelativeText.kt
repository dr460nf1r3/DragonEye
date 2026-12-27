package org.dr460nf1r3.dragoneye.core.chart.format

import kotlin.math.abs
import kotlin.math.roundToLong

private const val SECOND = 1000.0
private const val MINUTE = 60.0
private const val HOUR = 60.0
private const val DAY = 24.0
private const val MONTH = 30.44
private const val YEAR = 365.25

private const val FEW_SECONDS = 45
private const val FEW_MINUTES = 45
private const val FEW_HOURS = 22
private const val FEW_DAYS = 26
private const val FEW_MONTHS = 11

/** The distance to the present, with the limits that the library Moment.js has for Grafana. */
internal fun relativeText(milliseconds: Long): String {
    val seconds = abs(milliseconds) / SECOND
    val minutes = seconds / MINUTE
    val hours = minutes / HOUR
    val days = hours / DAY
    val text =
        when {
            seconds.roundToLong() < FEW_SECONDS -> "a few seconds"
            minutes.roundToLong() < FEW_MINUTES -> amountText(minutes, one = "a minute", many = "minutes")
            hours.roundToLong() < FEW_HOURS -> amountText(hours, one = "an hour", many = "hours")
            days.roundToLong() < FEW_DAYS -> amountText(days, one = "a day", many = "days")
            (days / MONTH).roundToLong() < FEW_MONTHS -> amountText(days / MONTH, one = "a month", many = "months")
            else -> amountText(days / YEAR, one = "a year", many = "years")
        }
    return if (milliseconds < 0) "in $text" else "$text ago"
}

private fun amountText(
    amount: Double,
    one: String,
    many: String,
): String = if (amount.roundToLong() <= 1) one else "${amount.roundToLong()} $many"
